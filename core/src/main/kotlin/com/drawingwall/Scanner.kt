package com.drawingwall

import org.opencv.calib3d.Calib3d
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfByte
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Rect
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgcodecs.Imgcodecs
import org.opencv.imgproc.Imgproc
import org.opencv.objdetect.ArucoDetector
import org.opencv.objdetect.DetectorParameters
import org.opencv.objdetect.Objdetect
import java.util.Random
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** A problem the child or parent can fix. The message is shown on the phone. */
class ScanException(message: String) : Exception(message)

/** Transparent PNGs: the cut-out drawing, and the handwritten name if there is one. */
class ScanResult(val kind: String, val art: ByteArray, val name: ByteArray?)

/**
 * Port of drawing-wall/scanner.py. [maskPng] returns the silhouette for a kind.
 * Load the OpenCV native library before creating this.
 */
class Scanner(private val maskPng: (String) -> ByteArray) {

    private val detector = ArucoDetector(
        Objdetect.getPredefinedDictionary(Objdetect.DICT_4X4_50),
        DetectorParameters().apply { set_cornerRefinementMethod(Objdetect.CORNER_REFINE_SUBPIX) },
    )

    /** One at a time, so memory use stays bounded. */
    @Synchronized
    fun scan(photo: ByteArray): ScanResult {
        val pool = MatPool()
        try {
            return scan(photo, pool)
        } finally {
            pool.release()
        }
    }

    private fun scan(photo: ByteArray, m: MatPool): ScanResult {
        val img = decode(photo, m)
        val (index, found) = findMarkers(img, m)
        if (found.size < 3) {
            throw ScanException("I can see ${found.size} of the 4 corner squares. Get the whole page in the photo.")
        }
        val kind = Sheets.KINDS[index]
        val page = flatten(img, found, m)

        val ax = Sheets.ART[0] / 2; val ay = Sheets.ART[1] / 2
        val aw = Sheets.ART[2] / 2; val ah = Sheets.ART[3] / 2
        val mask = m.add(Imgcodecs.imdecode(m.add(MatOfByte(*maskPng(kind))), Imgcodecs.IMREAD_GRAYSCALE))
        check(mask.cols() == aw && mask.rows() == ah) { "Mask for $kind is ${mask.size()}" }

        val fat = m.mat()
        Imgproc.dilate(mask, fat, m.add(Mat.ones(41, 41, CvType.CV_8U)))
        val fatPx = fat.bytes()
        val blank = BooleanArray(page.cols() * page.rows())
        for (y in 0 until ah) for (x in 0 until aw) {
            blank[(ay + y) * page.cols() + ax + x] = (fatPx[y * aw + x].toInt() and 255) < 10
        }
        for (y in ay + ah + 10 until ay + ah + 30) for (x in ax until ax + aw) blank[y * page.cols() + x] = true
        evenLight(page, blank)

        return ScanResult(kind, cutArt(page, mask, Rect(ax, ay, aw, ah), m), cutName(page, m))
    }

    private fun decode(photo: ByteArray, m: MatPool): Mat {
        // Very large photos are decoded at half size to save time and memory on the TV box.
        val flag = if (jpegLongSide(photo) >= 2 * MAX_SIDE) Imgcodecs.IMREAD_REDUCED_COLOR_2 else Imgcodecs.IMREAD_COLOR
        val img = if (photo.isEmpty()) Mat() else Imgcodecs.imdecode(m.add(MatOfByte(*photo)), flag)
        m.add(img)
        if (img.empty()) throw ScanException("I couldn't read that photo. Try taking a new one.")
        val s = MAX_SIDE.toDouble() / max(img.cols(), img.rows())
        if (s >= 1) return img
        val small = m.mat()
        Imgproc.resize(img, small, Size(), s, s, Imgproc.INTER_AREA)
        img.release()
        return small
    }

    /** Returns the sheet with the most visible corners: its kind index, and corner number to 4 points. */
    private fun findMarkers(img: Mat, m: MatPool): Pair<Int, Map<Int, Array<Point>>> {
        val gray = m.mat()
        Imgproc.cvtColor(img, gray, Imgproc.COLOR_BGR2GRAY)
        val corners = ArrayList<Mat>()
        val ids = m.mat()
        detector.detectMarkers(gray, corners, ids)
        corners.forEach { m.add(it) }
        val groups = HashMap<Int, HashMap<Int, Array<Point>>>()
        for (i in corners.indices) {
            val id = ids.get(i, 0)[0].toInt()
            if (id >= Sheets.KINDS.size * 4) continue
            val f = FloatArray(8)
            corners[i].get(0, 0, f)
            groups.getOrPut(id / 4) { HashMap() }[id % 4] =
                Array(4) { Point(f[it * 2].toDouble(), f[it * 2 + 1].toDouble()) }
        }
        val best = groups.maxByOrNull { it.value.size } ?: return -1 to emptyMap()
        return best.key to best.value
    }

    /** Straightens the page to a flat half-resolution scan. */
    private fun flatten(img: Mat, found: Map<Int, Array<Point>>, m: MatPool): Mat {
        val src = ArrayList<Point>()
        val dst = ArrayList<Point>()
        val e = (Sheets.MARK - 1).toDouble()
        for ((corner, pts) in found) {
            val (ox, oy) = Sheets.markerOrigin(corner)
            val x = ox.toDouble(); val y = oy.toDouble()
            src.addAll(pts)
            for (p in listOf(Point(x, y), Point(x + e, y), Point(x + e, y + e), Point(x, y + e))) {
                dst.add(Point(p.x / 2, p.y / 2))
            }
        }
        val h = m.add(Calib3d.findHomography(
            m.add(MatOfPoint2f(*src.toTypedArray())), m.add(MatOfPoint2f(*dst.toTypedArray())), Calib3d.RANSAC, 3.0))
        if (h.empty()) throw ScanException("The page looks too bent. Flatten it and try again.")
        val page = m.mat()
        Imgproc.warpPerspective(img, page, h, Size(Sheets.PAGE_W / 2.0, Sheets.PAGE_H / 2.0),
            Imgproc.INTER_LINEAR, Core.BORDER_CONSTANT, Scalar(255.0, 255.0, 255.0))
        return page
    }

    /** Fits a smooth lighting surface to bare paper, then divides it out so paper becomes white. */
    private fun evenLight(page: Mat, blank: BooleanArray) {
        val w = page.cols(); val h = page.rows()
        val px = page.bytes()
        val all = blank.indices.filter { blank[it] }
        val rnd = Random(0)
        val pick = IntArray(minOf(20000, all.size)) { all[rnd.nextInt(all.size)] }
        val basis = Array(pick.size) { basis((pick[it] % w) / w.toDouble(), (pick[it] / w) / h.toDouble()) }
        val keep = BooleanArray(pick.size) { true }
        var co = Array(3) { DoubleArray(6) }
        repeat(4) {                                   // drop stray crayon and shadow edges
            val ata = Array(6) { DoubleArray(6) }
            val atb = Array(3) { DoubleArray(6) }
            for (i in pick.indices) if (keep[i]) {
                val b = basis[i]
                for (r in 0..5) {
                    for (c in 0..5) ata[r][c] += b[r] * b[c]
                    for (ch in 0..2) atb[ch][r] += b[r] * (px[pick[i] * 3 + ch].toInt() and 255)
                }
            }
            co = Array(3) { solve(ata, atb[it]) }
            val res = DoubleArray(pick.size) { i ->
                (0..2).sumOf { ch -> (px[pick[i] * 3 + ch].toInt() and 255) - dot(basis[i], co[ch]) } / 3
            }
            var n = 0; var sum = 0.0; var sq = 0.0
            for (i in res.indices) if (keep[i]) { n++; sum += res[i]; sq += res[i] * res[i] }
            val limit = max(4.0, 2 * sqrt(max(0.0, sq / n - (sum / n) * (sum / n))))
            for (i in res.indices) keep[i] = abs(res[i]) < limit
        }
        for (y in 0 until h) for (x in 0 until w) {
            val b = basis(x / w.toDouble(), y / h.toDouble())
            for (ch in 0..2) {
                val i = (y * w + x) * 3 + ch
                px[i] = ((px[i].toInt() and 255) / max(dot(b, co[ch]), 40.0) * 255).toInt().coerceIn(0, 255).toByte()
            }
        }
        page.put(0, 0, px)
    }

    private fun cutArt(page: Mat, mask: Mat, area: Rect, m: MatPool): ByteArray {
        val hsv = m.mat()
        Imgproc.cvtColor(m.add(page.submat(area)), hsv, Imgproc.COLOR_BGR2HSV)
        val p = hsv.bytes()
        for (i in 1 until p.size step 3) {            // crayon looks pale on a TV
            p[i] = ((p[i].toInt() and 255) * 1.35).toInt().coerceAtMost(255).toByte()
        }
        hsv.put(0, 0, p)
        val bgr = m.mat()
        Imgproc.cvtColor(hsv, bgr, Imgproc.COLOR_HSV2BGR)
        val out = m.mat()
        Core.merge(listOf(bgr, mask), out)
        return png(m.add(out.submat(Imgproc.boundingRect(mask))), m)
    }

    private fun cutName(page: Mat, m: MatPool): ByteArray? {
        val box = m.add(page.submat(Rect(Sheets.NAME[0] / 2 + 7, Sheets.NAME[1] / 2 + 7,
            Sheets.NAME[2] / 2 - 14, Sheets.NAME[3] / 2 - 14)))
        val w = box.cols(); val h = box.rows()
        val px = box.bytes()
        val out = ByteArray(w * h * 4) { 30 }
        var x0 = w; var y0 = h; var x1 = -1; var y1 = -1; var count = 0
        for (y in 0 until h) for (x in 0 until w) {
            val i = (y * w + x) * 3
            val low = minOf(px[i].toInt() and 255, px[i + 1].toInt() and 255, px[i + 2].toInt() and 255)
            val ink = ((215 - low) * 2.5).toInt().coerceIn(0, 255)
            out[(y * w + x) * 4 + 3] = ink.toByte()
            if (ink > 120) {
                count++
                x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y)
            }
        }
        if (count <= 60) return null
        val rgba = m.add(Mat(h, w, CvType.CV_8UC4))
        rgba.put(0, 0, out)
        return png(m.add(rgba.submat(Rect(x0, y0, x1 - x0 + 1, y1 - y0 + 1))), m)
    }

    private fun png(img: Mat, m: MatPool): ByteArray {
        val buf = m.add(MatOfByte())
        check(Imgcodecs.imencode(".png", img, buf)) { "PNG encoding failed" }
        return buf.toArray()
    }

    private fun basis(x: Double, y: Double) = doubleArrayOf(1.0, x, y, x * y, x * x, y * y)

    private fun dot(a: DoubleArray, b: DoubleArray): Double {
        var s = 0.0
        for (i in a.indices) s += a[i] * b[i]
        return s
    }

    /** Gaussian elimination with pivoting. */
    private fun solve(a0: Array<DoubleArray>, b0: DoubleArray): DoubleArray {
        val n = b0.size
        val a = Array(n) { a0[it] + b0[it] }
        for (c in 0 until n) {
            val p = (c until n).maxByOrNull { abs(a[it][c]) }!!
            val t = a[c]; a[c] = a[p]; a[p] = t
            for (r in c + 1 until n) {
                val f = a[r][c] / a[c][c]
                for (k in c..n) a[r][k] -= f * a[c][k]
            }
        }
        val x = DoubleArray(n)
        for (r in n - 1 downTo 0) {
            var s = a[r][n]
            for (k in r + 1 until n) s -= a[r][k] * x[k]
            x[r] = s / a[r][r]
        }
        return x
    }

    private companion object {
        const val MAX_SIDE = 2400

        fun jpegLongSide(b: ByteArray): Int {
            fun u(i: Int) = b[i].toInt() and 255
            if (b.size < 4 || u(0) != 0xFF || u(1) != 0xD8) return 0
            var i = 2
            while (i + 9 < b.size && u(i) == 0xFF) {
                val t = u(i + 1)
                if (t in 0xC0..0xCF && t != 0xC4 && t != 0xC8 && t != 0xCC) {
                    return max(u(i + 5) * 256 + u(i + 6), u(i + 7) * 256 + u(i + 8))
                }
                i += 2 + u(i + 2) * 256 + u(i + 3)
            }
            return 0
        }
    }
}

/** Frees native image memory promptly instead of waiting for the garbage collector. */
private class MatPool {
    private val mats = ArrayList<Mat>()
    fun mat() = add(Mat())
    fun <T : Mat> add(mat: T): T { mats.add(mat); return mat }
    fun release() = mats.forEach { it.release() }
}

private fun Mat.bytes(): ByteArray {
    val out = ByteArray(rows() * cols() * channels())
    get(0, 0, out)
    return out
}
