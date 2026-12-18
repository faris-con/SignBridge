package com.signbridge.app

import com.signbridge.app.data.HttpRequest
import com.signbridge.app.data.HttpResult
import com.signbridge.app.data.HttpTransport

/** Answers HTTP calls from a lambda and remembers every request, so tests need no network. */
class FakeTransport(private val answer: (HttpRequest) -> HttpResult) : HttpTransport {

    val requests = mutableListOf<HttpRequest>()

    override fun execute(request: HttpRequest): HttpResult {
        requests.add(request)
        return answer(request)
    }

    fun last(): HttpRequest = requests.last()
}
