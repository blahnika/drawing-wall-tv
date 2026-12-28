package com.drawingwall

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import fi.iki.elonen.NanoHTTPD
import org.json.JSONObject
import java.io.DataInputStream

/**
 * Same routes and JSON as drawing-wall/server.py, plus /api/info and /qr.svg for the TV's help card.
 * [asset] reads a bundled file such as "www/tv.html", or returns null.
 * [address] is the URL phones should open, or null when there is no network.
 */
class WallServer(
    port: Int,
    private val scanner: Scanner,
    private val store: DrawingStore,
    private val asset: (String) -> ByteArray?,
    private val address: () -> String?,
    private val onError: (Throwable) -> Unit = {},
) : NanoHTTPD(port) {

    override fun serve(s: IHTTPSession): Response = try {
        if (s.method == Method.POST) post(s) else get(s.uri)
    } catch (e: Throwable) {           // Throwable: a huge photo can throw OutOfMemoryError
        onError(e)
        error(500, "Something went wrong. Try that again.")
    }

    private fun get(uri: String): Response = when {
        uri == "/" -> page("www/scan.html")
        uri == "/tv" -> page("www/tv.html")
        uri == "/scenes.js" -> asset("www/scenes.js")?.let { reply(200, "text/javascript; charset=utf-8", it) } ?: missing()
        uri == "/print" -> reply(200, HTML, printPage().toByteArray())
        uri == "/api/drawings" -> json(200, store.list())
        uri == "/api/info" -> json(200, JSONObject().put("url", address() ?: JSONObject.NULL)
            .put("background", store.background).toString())
        uri == "/qr.svg" -> address()?.let { reply(200, "image/svg+xml", qr(it).toByteArray()) } ?: missing()
        uri.startsWith("/img/") ->
            store.image(uri.removePrefix("/img/"))?.let { png(it) } ?: missing()
        uri.startsWith("/sheet/") -> {
            val kind = uri.removePrefix("/sheet/").removeSuffix(".png")
            (if (kind in Sheets.KINDS) asset("sheets/$kind.png") else null)?.let { png(it) } ?: missing()
        }
        else -> missing()
    }

    private fun post(s: IHTTPSession): Response {
        if (s.uri == "/api/scan") {
            val size = s.headers["content-length"]?.toLongOrNull() ?: return error(411, "No photo arrived.")
            if (size > MAX_UPLOAD) return error(413, "That photo is too big.")
            val photo = firstFile(readBody(s, size.toInt()))
            if (photo == null || photo.isEmpty()) return error(400, "No photo arrived.")
            return try {
                json(200, store.add(scanner.scan(photo)))
            } catch (e: ScanException) {
                error(422, e.message!!)
            }
        }
        val background = s.uri.startsWith("/api/background/")
        val id = s.uri.removePrefix(if (background) "/api/background/" else "/api/delete/")
        if (!(if (background) DrawingStore.BACKGROUND else DrawingStore.ID).matches(id)) return missing()
        readBody(s, s.headers["content-length"]?.toIntOrNull()?.coerceIn(0, 65536) ?: 0)
        if (background) store.background = id else store.remove(id)
        return json(200, """{"ok":true}""")
    }

    private fun readBody(s: IHTTPSession, size: Int): ByteArray {
        val body = ByteArray(maxOf(size, 0))
        DataInputStream(s.inputStream).readFully(body)
        return body
    }

    /**
     * The first file in a multipart upload. Used instead of NanoHTTPD's parseBody(), whose
     * 2.3.1 parser crashes on ordinary photos with ArrayIndexOutOfBoundsException.
     */
    private fun firstFile(body: ByteArray): ByteArray? {
        val firstLine = find(body, "\r\n".toByteArray(), 0)
        if (firstLine < 3 || body[0] != '-'.code.toByte()) return null
        val start = find(body, "\r\n\r\n".toByteArray(), firstLine)
        if (start < 0) return null
        val end = find(body, "\r\n".toByteArray() + body.copyOf(firstLine), start + 4)
        return if (end < 0) null else body.copyOfRange(start + 4, end)
    }

    private fun find(data: ByteArray, wanted: ByteArray, from: Int): Int {
        for (i in from..data.size - wanted.size) {
            var k = 0
            while (k < wanted.size && data[i + k] == wanted[k]) k++
            if (k == wanted.size) return i
        }
        return -1
    }

    private fun printPage() =
        "<!doctype html><title>Sheets</title><style>@page{size:letter;margin:0}body{margin:0}" +
            "img{width:100%;display:block;break-after:page}</style>" +
            Sheets.KINDS.joinToString("") { """<img src="/sheet/$it.png" alt="$it">""" }

    private fun qr(text: String): String {
        val q = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0)
        val path = StringBuilder()
        for (y in 0 until q.height) for (x in 0 until q.width) if (q.get(x, y)) path.append("M$x ${y}h1v1h-1z")
        return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${q.width} ${q.height}" shape-rendering="crispEdges">""" +
            """<path fill="#fff" d="M0 0h${q.width}v${q.height}H0z"/><path d="$path"/></svg>"""
    }

    private fun page(name: String) = asset(name)?.let { reply(200, HTML, it) } ?: missing()
    private fun json(code: Int, body: String) = reply(code, "application/json", body.toByteArray())
    private fun error(code: Int, message: String) = json(code, JSONObject().put("error", message).toString())
    private fun missing() = error(404, "Not found")
    private fun png(b: ByteArray) = reply(200, "image/png", b, "max-age=86400")

    private fun reply(code: Int, type: String, body: ByteArray, cache: String = "no-store"): Response =
        newFixedLengthResponse(status(code), type, body.inputStream(), body.size.toLong())
            .apply { addHeader("Cache-Control", cache) }

    private fun status(code: Int) = object : Response.IStatus {
        override fun getRequestStatus() = code
        override fun getDescription() = "$code " + when (code) {
            200 -> "OK"; 400 -> "Bad Request"; 404 -> "Not Found"; 411 -> "Length Required"
            413 -> "Payload Too Large"; 422 -> "Unprocessable Entity"; else -> "Internal Server Error"
        }
    }

    companion object {
        const val PORT = 8080
        private const val MAX_UPLOAD = 30L * 1024 * 1024
        private const val HTML = "text/html; charset=utf-8"
    }
}
