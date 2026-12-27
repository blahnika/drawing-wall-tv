package com.drawingwall

import java.io.File
import java.util.concurrent.CountDownLatch

/** Runs the Cube's server on a computer. Args: assets folder, data folder, optional port. */
fun main(args: Array<String>) {
    nu.pattern.OpenCV.loadLocally()
    val assets = File(args[0])
    val port = args.getOrNull(2)?.toInt() ?: WallServer.PORT
    val read = { p: String -> File(assets, p).takeIf { it.isFile }?.readBytes() }
    WallServer(port, Scanner { read("masks/$it.png")!! }, DrawingStore(File(args[1])), read,
        { "http://localhost:$port" }, { it.printStackTrace() }).start(30_000, false)
    println("Open http://localhost:$port/tv and http://localhost:$port/")
    CountDownLatch(1).await()
}
