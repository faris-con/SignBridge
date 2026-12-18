package com.signbridge.app.data

import com.signbridge.app.BuildConfig

/**
 * إعدادات مشروع Supabase.
 *
 * الـ URL والـ anon key مش مكتوبين هنا في الكود، بيتقروا وقت البناء من ملف
 * supabase.properties اللي في جذر المشروع (أو من -Psupabase.url / -Psupabase.anonKey)
 * وبيتحطوا في BuildConfig. الملف ده مش بيتعمل له commit (شوف .gitignore).
 *
 * الـ anon key ده key عام ومن حقه يبقى جوه التطبيق: هو مش بيدّي أي صلاحية زيادة،
 * الصلاحيات كلها بتتحدد بقواعد Row Level Security في الداتابيز.
 * مفتاح service_role مينفعش يتحط هنا ولا في أي حتة في التطبيق.
 *
 * لو الملف مش موجود، التطبيق بيفضل شغال عادي (الكاميرا والتعرف على الحروف)
 * بس شاشة الحساب بتقول إن السيرفر مش متظبط.
 */
object SupabaseConfig {

    val url: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    /** لو الإعدادات ناقصة بنقفل الحساب ونقول للمستخدم، بدل ما الطلبات تفشل بشكل غامض. */
    val isConfigured: Boolean
        get() = url.startsWith("http") && anonKey.isNotEmpty()
}
