package com.signbridge.app.data

import android.content.Context
import com.signbridge.app.Prefs

/**
 * كل حاجة ليها علاقة بالحساب والرسائل بتمر من هنا:
 * التسجيل، تسجيل الدخول، تسجيل الخروج، وحفظ وقراءة الرسائل.
 *
 * الشاشات بتنادي الكلاس ده بس، ومش عارفة حاجة عن HTTP ولا عن Supabase.
 * الملفات التانية اللي بيستخدمها:
 *   SupabaseAuth.kt        -> كلام مع Supabase Auth (تسجيل / دخول / توكن جديد / خروج)
 *   MessagesRepository.kt  -> كلام مع جدول messages في Postgres
 *   Session.kt             -> مكان تخزين مين داخل دلوقتي على الموبايل
 */
class AccountManager(
    context: Context,
    private val auth: SupabaseAuth = SupabaseAuth(),
    private val messages: MessagesRepository = MessagesRepository()
) {

    private val app: Context = context.applicationContext

    sealed class SignUp {
        /** الحساب اتعمل ودخلنا على طول. */
        object SignedIn : SignUp()

        /** الحساب اتعمل بس المشروع بيطلب تأكيد الإيميل قبل الدخول. */
        object ConfirmationSent : SignUp()

        data class Failed(val error: AppError) : SignUp()
    }

    /**
     * إنشاء حساب جديد:
     * 1. نتأكد من البيانات على الموبايل الأول (اسم، إيميل صح، باسورد 8 حروف، تأكيد الباسورد).
     * 2. نبعتهم لـ Supabase Auth، وهو اللي بيحفظ الباسورد مشفّر عنده (إحنا مش بنشوفه ولا بنخزنه).
     * 3. لو رجع access token، بنحفظه في Session فالتطبيق يفضل فاتح على الحساب ده.
     */
    suspend fun signUp(name: String, email: String, password: String, confirm: String): SignUp {
        AuthRules.validateSignup(name, email, password, confirm)?.let { return SignUp.Failed(it) }

        val cleanEmail = AuthRules.normalizeEmail(email)
        return when (val result = auth.signUp(cleanEmail, password, name.trim())) {
            is SupabaseAuth.Result.Success -> {
                saveSession(result.tokens)
                SignUp.SignedIn
            }
            is SupabaseAuth.Result.NeedsConfirmation -> SignUp.ConfirmationSent
            is SupabaseAuth.Result.Failure -> SignUp.Failed(result.error)
        }
    }

    /**
     * تسجيل الدخول: نبعت الإيميل والباسورد لـ Supabase، ولو صح بيرجع توكن،
     * بنحفظه في Session وبكده بنفضل داخلين حتى بعد ما نقفل التطبيق.
     * بترجع null معناها "تمام، دخل".
     */
    suspend fun signIn(email: String, password: String): AppError? {
        AuthRules.validateLogin(email, password)?.let { return it }
        return when (val result = auth.signIn(AuthRules.normalizeEmail(email), password)) {
            is SupabaseAuth.Result.Success -> {
                saveSession(result.tokens)
                null
            }
            is SupabaseAuth.Result.NeedsConfirmation -> AppError.EMAIL_NOT_CONFIRMED
            is SupabaseAuth.Result.Failure -> result.error
        }
    }

    /** خروج: بنقوله للسيرفر (لو النت موجود) وبعدين بنمسح التوكن من الموبايل. */
    suspend fun signOut() {
        val stored = Session.stored(app)
        auth.signOut(stored?.accessToken.orEmpty())
        Session.signOut(app)
    }

    /** رسائل الحساب اللي داخل دلوقتي بس، الأحدث الأول. */
    suspend fun messages(): List<MessagesRepository.Message> {
        if (Session.isGuest(app)) return guestMessages()
        val (token, userId) = credentials()
        return messages.list(token, userId)
    }

    /**
     * حفظ جملة في الرسائل.
     * لو في حساب داخل: بتتحفظ في جدول messages على Supabase مربوطة بالـ user id بتاعه.
     * لو زائر: بتتحفظ على الموبايل بس (SharedPreferences) وبتظهر في نفس الشاشة.
     * بترجع الخطأ اللي حصل، أو null لو اتحفظت.
     */
    suspend fun saveMessage(text: String): AppError? {
        val clean = text.trim()
        if (clean.isEmpty()) return null

        if (Session.isGuest(app)) {
            Prefs.addMessage(app, clean, System.currentTimeMillis())
            return null
        }
        val (token, userId) = try {
            credentials()
        } catch (e: AppErrorException) {
            return e.error
        }
        return try {
            messages.add(token, userId, clean)
            null
        } catch (e: AppErrorException) {
            e.error
        }
    }

    /** الحذف كمان مربوط بالحساب: بيتبعت الـ user id مع الـ id بتاع الرسالة. */
    suspend fun deleteMessage(id: String) {
        if (Session.isGuest(app)) {
            Prefs.deleteMessage(app, id)
            return
        }
        val (token, userId) = credentials()
        messages.delete(token, userId, id)
    }

    /** اسم صاحب الحساب عشان التحية في الرئيسية، وفاضي لو زائر. */
    fun displayName(): String {
        val stored = Session.stored(app)
        if (stored != null && stored.name.isNotBlank()) return stored.name
        return Prefs.name(app)
    }

    /**
     * بيرجع access token صالح + الـ user id.
     * الـ token بيعيش ساعة، فلو قرب يخلص بنجيبه من جديد بـ refresh token،
     * ولو الـ refresh نفسه مرفوض بنعمل خروج ونقول للمستخدم يدخل تاني.
     */
    private suspend fun credentials(): Pair<String, String> {
        val stored = Session.stored(app) ?: throw AppErrorException(AppError.NOT_SIGNED_IN)
        val stillGood = stored.accessToken.isNotEmpty() &&
            stored.expiresAtMillis - 60_000L > System.currentTimeMillis()
        if (stillGood) return stored.accessToken to stored.userId

        val refreshed = auth.refresh(stored.refreshToken)
        if (refreshed == null) {
            Session.signOut(app)
            throw AppErrorException(AppError.SESSION_EXPIRED)
        }
        Session.updateTokens(app, refreshed.accessToken, refreshed.refreshToken, refreshed.expiresAtMillis)
        return refreshed.accessToken to refreshed.userId.ifEmpty { stored.userId }
    }

    private fun saveSession(tokens: SupabaseAuth.Tokens) {
        Session.save(
            app,
            userId = tokens.userId,
            email = tokens.email,
            name = tokens.name,
            accessToken = tokens.accessToken,
            refreshToken = tokens.refreshToken,
            expiresAtMillis = tokens.expiresAtMillis
        )
        if (tokens.name.isNotBlank()) Prefs.setName(app, tokens.name)
    }

    /** نفس ترتيب السيرفر: الأحدث الأول. */
    private fun guestMessages(): List<MessagesRepository.Message> =
        Prefs.messages(app)
            .sortedByDescending { it.time }
            .map { MessagesRepository.Message(it.id, it.text, it.time) }
}
