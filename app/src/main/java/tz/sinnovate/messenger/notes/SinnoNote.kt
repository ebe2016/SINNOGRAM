/*
 * File: SinnoNote.kt
 * Purpose: SIN-A18 – keeps the notes of SINNONOTE on this phone.
 * What it does: One file, sinnonote.json, and a folder of pictures, sinnonote_pics, both in the app's own folder, so they are in the
 *               SINNOGRAM full backup. Every change is written at once and in one piece, so a note is not lost when the phone stops.
 *               A notebook is a project from the project sheets, or one of the owner's own. This file never sends anything.
 * Created: 2026-12-28 (B11)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object SinnoNote {
    const val FILE = "sinnonote.json"
    const val PICS = "sinnonote_pics"
    private class Data(val notes: MutableList<NoteRules.Note>, var projects: List<Pair<String, String>>, val people: MutableList<String>,
                       val own: MutableList<String>, val sections: MutableList<String>)

    private var data: Data? = null
    @Volatile var broken = ""                       // why the notes could not be read; nothing is written then
        private set

    // The projects until the sheets were read once on this phone
    private val FIRST = listOf("SVT-ERP" to "SVT app", "SIN" to "SINNOGRAM", "ERMS" to "ERMS Reports Helper", "PEP" to "JAZAPEPMIS")

    private fun file(ctx: Context) = AtomicFile(File(ctx.applicationContext.filesDir, FILE))
    private fun strings(a: JSONArray?): List<String> = (0 until (a?.length() ?: 0)).map { a!!.optString(it) }.filter { it.isNotBlank() }

    // [P001] Read once, then keep in memory
    @Synchronized private fun load(ctx: Context): Data {
        data?.let { return it }
        val f = File(ctx.applicationContext.filesDir, FILE)
        val o = if (!f.exists() && !File(f.path + ".bak").exists()) JSONObject() else try {
            JSONObject(file(ctx).readFully().toString(Charsets.UTF_8)).also { broken = "" }
        } catch (e: Exception) { broken = "The notes file could not be read (${e.message?.take(80)}). It was left as it is."; JSONObject() }
        val a = o.optJSONArray("notes") ?: JSONArray()
        val notes = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map {
            NoteRules.Note(it.optLong("id"), it.optString("text"), it.optString("book"), it.optString("section").ifBlank { NoteRules.SECTIONS[0] },
                it.optString("who"), strings(it.optJSONArray("pics")), it.optLong("created"), it.optLong("changed"), it.optString("thread"),
                it.optLong("sentAt"), it.optBoolean("done"))
        }.filter { it.id > 0L }
        val p = o.optJSONArray("projects") ?: JSONArray()
        val projects = (0 until p.length()).mapNotNull { p.optJSONObject(it) }.map { it.optString("key") to it.optString("name") }.filter { it.first.isNotBlank() }
        return Data(notes.toMutableList(), projects.ifEmpty { FIRST }, strings(o.optJSONArray("people")).toMutableList(),
            strings(o.optJSONArray("own")).toMutableList(), strings(o.optJSONArray("sections")).toMutableList()).also { data = it }
    }

    @Synchronized private fun save(ctx: Context): Boolean {
        val d = data ?: return false
        if (broken.isNotEmpty()) return false
        val o = JSONObject().put("format", 1)
            .put("notes", JSONArray(d.notes.map { n ->
                JSONObject().put("id", n.id).put("text", n.text).put("book", n.book).put("section", n.section).put("who", n.who).put("pics", JSONArray(n.pics))
                    .put("created", n.created).put("changed", n.changed).put("thread", n.thread).put("sentAt", n.sentAt).put("done", n.done)
            }))
            .put("projects", JSONArray(d.projects.map { JSONObject().put("key", it.first).put("name", it.second) }))
            .put("people", JSONArray(d.people)).put("own", JSONArray(d.own)).put("sections", JSONArray(d.sections))
        val f = file(ctx)
        val out = try { f.startWrite() } catch (_: Exception) { return false }
        return try { out.write(o.toString().toByteArray(Charsets.UTF_8)); f.finishWrite(out); true } catch (_: Exception) { f.failWrite(out); false }
    }

    // After a restore the file is another one
    @Synchronized fun forget() { data = null; broken = "" }

    // A backup is merged note by note: what is on this phone stays, what is missing is added
    fun merge(here: String, backup: String): String = try {
        val a = JSONObject(here); val b = JSONObject(backup)
        val notes = a.optJSONArray("notes") ?: JSONArray()
        val ids = (0 until notes.length()).mapNotNull { notes.optJSONObject(it)?.optLong("id") }.toSet()
        val more = b.optJSONArray("notes") ?: JSONArray()
        (0 until more.length()).mapNotNull { more.optJSONObject(it) }.filter { it.optLong("id") !in ids }.forEach { notes.put(it) }
        a.put("notes", notes)
        for (k in listOf("people", "own", "sections")) a.put(k, JSONArray((strings(a.optJSONArray(k)) + strings(b.optJSONArray(k))).distinct()))
        a.toString()
    } catch (_: Exception) { here }

    // [P002] The notes, newest first
    @Synchronized fun all(ctx: Context): List<NoteRules.Note> = load(ctx).notes.sortedByDescending { it.changed }
    @Synchronized fun one(ctx: Context, id: Long): NoteRules.Note? = load(ctx).notes.firstOrNull { it.id == id }

    @Synchronized fun fresh(ctx: Context, book: String = "", section: String = NoteRules.SECTIONS[0]): NoteRules.Note {
        val now = System.currentTimeMillis()
        val id = maxOf(now, (load(ctx).notes.maxOfOrNull { it.id } ?: 0L) + 1)
        return NoteRules.Note(id, book = book, section = section, created = now, changed = now)
    }

    @Synchronized fun put(ctx: Context, n: NoteRules.Note): Boolean {
        val d = load(ctx)
        if (broken.isNotEmpty()) return false
        val at = d.notes.indexOfFirst { it.id == n.id }
        if (at >= 0 && d.notes[at] == n) return true
        val c = n.copy(text = n.text.take(NoteRules.MAX_NOTE), changed = System.currentTimeMillis())
        if (at >= 0) d.notes[at] = c else d.notes.add(c)
        return save(ctx)
    }

    @Synchronized fun remove(ctx: Context, id: Long): Boolean {
        val d = load(ctx)
        val n = d.notes.firstOrNull { it.id == id } ?: return true
        d.notes.remove(n)
        if (!save(ctx)) { d.notes.add(n); return false }
        n.pics.forEach { try { pic(ctx, it).delete() } catch (_: Exception) { } }
        return true
    }

    // [P003] Notebooks, sections and people
    @Synchronized fun books(ctx: Context): List<Pair<String, String>> = load(ctx).let { d -> d.projects + (NoteRules.MINE to name(NoteRules.MINE)) + d.own.map { (NoteRules.OWN + it) to it } }
    @Synchronized fun bookName(ctx: Context, key: String): String = if (key.isBlank()) "No project yet" else if (key.startsWith(NoteRules.OWN)) name(key) else load(ctx).projects.firstOrNull { it.first == key }?.second ?: key
    private fun name(key: String) = key.removePrefix(NoteRules.OWN)
    @Synchronized fun sections(ctx: Context): List<String> = (NoteRules.SECTIONS + load(ctx).sections).distinct()
    @Synchronized fun people(ctx: Context): List<String> = (NoteRules.AIS + load(ctx).people).distinct()

    private fun add(ctx: Context, list: MutableList<String>, s: String): Boolean {
        val w = s.trim().replace(Regex("\\s+"), " ").take(40)
        if (w.isEmpty()) return false
        if (list.none { it.equals(w, true) }) list.add(w)
        return save(ctx)
    }
    @Synchronized fun addBook(ctx: Context, s: String) = load(ctx).let { add(ctx, it.own, s) }
    @Synchronized fun addSection(ctx: Context, s: String) = load(ctx).let { add(ctx, it.sections, s) }
    @Synchronized fun addPerson(ctx: Context, s: String) = load(ctx).let { add(ctx, it.people, s) }

    // The names of the projects follow the sheets once these were read
    @Synchronized fun follow(ctx: Context, b: ProjectBoard.Board?) {
        val list = b?.projects?.filter { it.key != ProjectBoard.SHARED }?.map { it.key to it.name } ?: return
        val d = load(ctx)
        if (list.isEmpty() || list == d.projects) return
        val used = d.notes.map { it.book }.toSet()
        d.projects = list + d.projects.filter { p -> p.first in used && list.none { it.first == p.first } }
        save(ctx)
    }

    // [P004] Pictures: JPEG files, named by the note
    fun pic(ctx: Context, name: String): File = File(File(ctx.applicationContext.filesDir, PICS), File(name).name)
    fun keepPic(ctx: Context, note: Long, b64: String): String? = try {
        val name = "${note}_${System.currentTimeMillis()}.jpg"
        val f = pic(ctx, name); f.parentFile?.mkdirs(); f.writeBytes(Base64.decode(b64, Base64.DEFAULT)); name
    } catch (_: Exception) { null }

    fun bitmap(ctx: Context, name: String, side: Int): Bitmap? = try {
        val path = pic(ctx, name).path
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        var s = 1; while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= side) s *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })
    } catch (_: Throwable) { null }

    // [P005] Where a note stands, from the sheets as they were last read
    fun item(n: NoteRules.Note): ProjectBoard.Item? = if (!n.sent) null else ProjectSheets.board?.project(n.book)?.items?.firstOrNull { it.id == n.thread }
    fun state(n: NoteRules.Note): NoteRules.State = item(n).let { i ->
        NoteRules.state(n, i?.minutes?.map { it.from } ?: emptyList(), i != null && ProjectBoard.isClosed(i), ProjectBoard.OWNER) }
}
