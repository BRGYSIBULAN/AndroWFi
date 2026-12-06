package com.androwfi.vendolite.portal

import com.androwfi.vendolite.data.RedemptionResult
import com.androwfi.vendolite.data.VoucherRepository
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.runBlocking

/** Lightweight LAN portal hosted by the Android controller. Captive redirection needs gateway support. */
class CustomerPortalServer(
    private val repository: VoucherRepository,
    port: Int = 8088
) : NanoHTTPD("0.0.0.0", port) {

    override fun serve(session: IHTTPSession): Response {
        if (session.method == Method.GET && session.uri == "/") {
            return htmlResponse(portalPage())
        }
        if (session.method == Method.POST && session.uri == "/redeem") {
            return try {
                val files = HashMap<String, String>()
                session.parseBody(files)
                val code = session.parms["code"].orEmpty()
                val result = runBlocking {
                    repository.redeem(code, session.remoteIpAddress)
                }
                htmlResponse(resultPage(result))
            } catch (error: Exception) {
                htmlResponse(resultPage(null, error.message ?: "Request could not be processed"))
            }
        }
        return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
    }

    private fun htmlResponse(content: String): Response =
        newFixedLengthResponse(Response.Status.OK, MIME_HTML, content)

    private fun portalPage(): String = """
        <!doctype html><html lang="en"><head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta charset="utf-8"><title>AndroWFi Wi-Fi Access</title>
        <style>
        *{box-sizing:border-box}body{margin:0;background:#f1f5f2;color:#173b2b;font:16px Arial,sans-serif}
        main{max-width:420px;margin:10vh auto;padding:28px;background:#fff;border-radius:18px;box-shadow:0 8px 30px #173b2b18}
        h1{margin:0 0 8px;font-size:25px}p{color:#587064;line-height:1.5}
        input,button{width:100%;padding:14px;border-radius:10px;font-size:16px}
        input{border:1px solid #cbd8cf;margin:16px 0}button{border:0;background:#176b45;color:#fff;font-weight:bold}
        small{display:block;margin-top:18px;color:#718278}
        </style></head><body><main>
        <h1>AndroWFi Wi-Fi Access</h1><p>Enter your voucher code to request a session.</p>
        <form method="post" action="/redeem">
        <input name="code" maxlength="32" autocomplete="off" placeholder="Voucher code" required>
        <button type="submit">Connect</button></form>
        <small>Voucher validation is handled by the local AndroWFi controller.</small>
        </main></body></html>
    """.trimIndent()

    private fun resultPage(result: RedemptionResult?, error: String? = null): String {
        val message = when (result) {
            is RedemptionResult.Accepted ->
                "Voucher accepted. Session ends at " +
                    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date(result.session.endsAt)) + "."
            RedemptionResult.NotFound -> "Voucher code not found."
            RedemptionResult.AlreadyUsed -> "This voucher has already been used."
            RedemptionResult.Blocked -> "This voucher is blocked. Please contact the operator."
            RedemptionResult.Expired -> "This voucher has expired."
            null -> error ?: "Unable to process this voucher."
        }
        val safeMessage = message.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;")
        return """
            <!doctype html><html lang="en"><head>
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <meta charset="utf-8"><title>Voucher Result</title>
            <style>body{font:16px Arial;background:#f1f5f2;color:#173b2b;padding:10vh 18px}
            main{max-width:420px;margin:auto;background:white;padding:28px;border-radius:18px}
            a{display:inline-block;margin-top:18px;color:#176b45}</style></head>
            <body><main><h2>AndroWFi</h2><p>$safeMessage</p>
            <a href="/">Back to voucher page</a></main></body></html>
        """.trimIndent()
    }
}
