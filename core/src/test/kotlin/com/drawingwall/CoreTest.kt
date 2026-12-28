package com.drawingwall

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.BeforeClass
import org.junit.Test
import org.opencv.core.Mat
import org.opencv.core.MatOfByte
import org.opencv.imgcodecs.Imgcodecs
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import kotlin.math.abs

/** Compares the Kotlin scanner with results saved from the Python original (tools/make_test_photos.py). */
class CoreTest {
    companion object {
        @JvmStatic @BeforeClass fun load() = nu.pattern.OpenCV.loadLocally()
        private val ASSETS = File("../app/src/main/assets")
    }

    private fun res(n: String) = javaClass.getResourceAsStream("/$n")!!.readBytes()
    private fun asset(p: String) = File(ASSETS, p).takeIf { it.isFile }?.readBytes()
    private val scanner by lazy { Scanner { asset("masks/$it.png")!! } }
    private fun png(b: ByteArray): Mat = Imgcodecs.imdecode(MatOfByte(*b), Imgcodecs.IMREAD_UNCHANGED)

    private fun difference(a: Mat, b: Mat): Double {
        assertEquals(b.size(), a.size()); assertEquals(4, a.channels())
        val n = a.rows() * a.cols() * 4
        val x = ByteArray(n).also { a.get(0, 0, it) }
        val y = ByteArray(n).also { b.get(0, 0, it) }
        var sum = 0L; var count = 0
        for (i in 0 until n step 4) if (y[i + 3].toInt() == -1) {
            for (c in 0..2) { sum += abs((x[i + c].toInt() and 255) - (y[i + c].toInt() and 255)); count++ }
        }
        return sum.toDouble() / count
    }

    @Test fun matchesPython() {
        for (kind in Sheets.KINDS) {
            val t = System.nanoTime()
            val r = scanner.scan(res("$kind.jpg"))
            val ms = (System.nanoTime() - t) / 1_000_000
            assertEquals(kind, r.kind)
            val d = difference(png(r.art), png(res("$kind-art.png")))
            println("$kind: average color difference %.2f of 255, $ms ms".format(d))
            assertTrue("$kind differs by $d", d < 3)
            assertNotNull("$kind name", r.name)
        }
    }

    @Test fun friendlyErrors() {
        val few = assertThrows(ScanException::class.java) { scanner.scan(res("two-corners.jpg")) }
        assertTrue(few.message!!, few.message!!.contains("2 of the 4"))
        assertThrows(ScanException::class.java) { scanner.scan("not a photo".toByteArray()) }
    }

    @Test fun serverRoundTrip() {
        val dir = Files.createTempDirectory("wall").toFile()
        val server = WallServer(0, scanner, DrawingStore(dir, keep = 2), ::asset, { "http://10.0.0.5:8080" }, { it.printStackTrace() })
        server.start(10_000, true)
        val base = "http://127.0.0.1:${server.listeningPort}"
        fun call(path: String, body: ByteArray? = null, type: String = "text/plain"): Pair<Int, ByteArray> {
            val c = URL(base + path).openConnection() as HttpURLConnection
            if (body != null) {
                c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("Content-Type", type)
                c.outputStream.use { it.write(body) }
            }
            return c.responseCode to ((if (c.responseCode < 400) c.inputStream else c.errorStream)?.readBytes() ?: ByteArray(0))
        }
        fun upload(name: String): Pair<Int, JSONObject> {
            val b = ByteArrayOutputStream()
            b.write("--XX\r\nContent-Disposition: form-data; name=\"photo\"; filename=\"image.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n".toByteArray())
            b.write(res(name)); b.write("\r\n--XX--\r\n".toByteArray())
            val (code, body) = call("/api/scan", b.toByteArray(), "multipart/form-data; boundary=XX")
            return code to JSONObject(String(body))
        }
        try {
            for (p in listOf("/", "/tv", "/scenes.js", "/print", "/sheet/dino.png", "/qr.svg")) assertEquals(p, 200, call(p).first)
            for (p in listOf("/img/index.json", "/img/../index.json", "/sheet/cat.png", "/nope")) assertEquals(p, 404, call(p).first)
            assertEquals("http://10.0.0.5:8080", JSONObject(String(call("/api/info").second)).getString("url"))

            fun background() = JSONObject(String(call("/api/info").second)).getString("background")
            assertEquals("snow", background())
            assertEquals(200, call("/api/background/space", ByteArray(0)).first)
            assertEquals(404, call("/api/background/../space", ByteArray(0)).first)
            assertEquals("space", background())
            assertEquals("the background survives a restart", "space", DrawingStore(dir).background)

            val (code, first) = upload("bunny.jpg")
            assertEquals(200, code); assertEquals("bunny", first.getString("kind"))
            assertEquals(200, call("/img/${first.getString("id")}.png").first)
            assertEquals(200, call("/img/${first.getString("id")}-name.png").first)
            assertEquals(422, upload("two-corners.jpg").first)

            upload("dino.jpg"); val last = upload("fish.jpg").second.getString("id")
            val kinds = JSONArray(DrawingStore(dir).list()).map { (it as JSONObject).getString("kind") }
            assertEquals("oldest is dropped, and the list survives a restart", listOf("dino", "fish"), kinds)
            assertEquals(404, call("/img/${first.getString("id")}.png").first)

            assertEquals(200, call("/api/delete/$last", ByteArray(0)).first)
            assertEquals(1, JSONArray(String(call("/api/drawings").second)).length())
        } finally {
            server.stop(); dir.deleteRecursively()
        }
    }
}
