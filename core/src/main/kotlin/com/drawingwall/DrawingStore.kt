package com.drawingwall

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID

/** Saved drawings: PNG files plus index.json, newest last. Also remembers the chosen background. */
class DrawingStore(private val dir: File, private val keep: Int = 200) {

    private class Item(val id: String, val kind: String, val hasName: Boolean, val time: Double) {
        fun json(): JSONObject = JSONObject().put("id", id).put("kind", kind).put("name", hasName).put("t", time)
    }

    private val index = File(dir, "index.json")
    private val items = ArrayList<Item>()
    private val backgroundFile = File(dir, "background.txt")

    /** A scene id from scenes.js. The TV shows the snowy forest if it doesn't know the id. */
    var background: String = "snow"
        @Synchronized get
        @Synchronized set(value) {
            backgroundFile.writeText(value)
            field = value
        }

    init {
        dir.mkdirs()
        if (backgroundFile.isFile) backgroundFile.readText().takeIf { BACKGROUND.matches(it) }?.let { background = it }
        if (index.exists()) {
            try {
                val a = JSONArray(index.readText())
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    items.add(Item(o.getString("id"), o.getString("kind"), o.getBoolean("name"), o.getDouble("t")))
                }
            } catch (e: Exception) {
                items.clear()
                index.copyTo(File(dir, "index-damaged.json"), overwrite = true)
            }
        }
    }

    @Synchronized
    fun list(): String = JSONArray().apply { items.forEach { put(it.json()) } }.toString()

    @Synchronized
    fun add(r: ScanResult): String {
        val id = UUID.randomUUID().toString().replace("-", "").take(12)
        val item = Item(id, r.kind, r.name != null, System.currentTimeMillis() / 1000.0)
        File(dir, "$id.png").writeBytes(r.art)
        r.name?.let { File(dir, "$id-name.png").writeBytes(it) }
        items.add(item)
        val old = ArrayList<Item>()
        while (items.size > keep) old.add(items.removeAt(0))
        save()
        old.forEach { deleteFiles(it.id) }
        return item.json().toString()
    }

    @Synchronized
    fun remove(id: String) {
        if (items.removeAll { it.id == id }) {
            save()
            deleteFiles(id)
        }
    }

    /** Null unless [name] is exactly a drawing file, so other files can't be requested. */
    fun image(name: String): ByteArray? =
        if (FILE.matches(name)) File(dir, name).takeIf { it.isFile }?.readBytes() else null

    private fun deleteFiles(id: String) {
        File(dir, "$id.png").delete()
        File(dir, "$id-name.png").delete()
    }

    private fun save() {
        val tmp = File(dir, "index.json.tmp")
        tmp.writeText(list())
        if (!tmp.renameTo(index)) throw IOException("Could not save the drawing list")
    }

    companion object {
        val ID = Regex("[0-9a-f]{12}")
        val BACKGROUND = Regex("[a-z]{1,20}")
        private val FILE = Regex("[0-9a-f]{12}(-name)?\\.png")
    }
}
