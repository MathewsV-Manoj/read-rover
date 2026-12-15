package com.vaaniread.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class WeeklySummary(
    val readings: Int,
    val minutes: Int,
    val avgAccuracy: Int,
    val bestWcpm: Int,
    val wcpmChange: Int,
    val stars: Int,
    val strongRetells: Int
)

class LocalStore(context: Context) {

    private val prefs = context.getSharedPreferences("vaaniread_store_v1", Context.MODE_PRIVATE)

    var hasConsent: Boolean
        get() = prefs.getBoolean("consent", false)
        set(value) = prefs.edit().putBoolean("consent", value).apply()

    var theme: ThemePalette
        get() = ThemePalette.fromName(prefs.getString("theme", ThemePalette.SUNNY.name) ?: ThemePalette.SUNNY.name)
        set(value) = prefs.edit().putString("theme", value.name).apply()

    var fontScale: Float
        get() = prefs.getFloat("font_scale", 1.0f)
        set(value) = prefs.edit().putFloat("font_scale", value).apply()

    var activeStudentId: String
        get() = prefs.getString("active_student", "") ?: ""
        set(value) = prefs.edit().putString("active_student", value).apply()

    fun students(): List<Student> {
        val raw = prefs.getString("students_json", null)
        if (raw.isNullOrBlank()) {
            val defaultStudent = Student("stu-default", "Student 1", 3)
            saveStudents(listOf(defaultStudent))
            activeStudentId = defaultStudent.id
            return listOf(defaultStudent)
        }
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { idx ->
            val o = arr.getJSONObject(idx)
            Student(o.getString("id"), o.getString("name"), o.getInt("grade"))
        }
    }

    fun activeStudent(): Student {
        val list = students()
        return list.firstOrNull { it.id == activeStudentId } ?: list.first().also { activeStudentId = it.id }
    }

    fun addStudent(name: String, grade: Int): Student {
        val created = Student("stu-${UUID.randomUUID().toString().take(8)}", name.ifBlank { "Student" }, grade.coerceIn(1, 7))
        val updated = students() + created
        saveStudents(updated)
        activeStudentId = created.id
        return created
    }

    private fun saveStudents(list: List<Student>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("grade", s.grade)
            })
        }
        prefs.edit().putString("students_json", arr.toString()).apply()
    }

    fun customPassages(): List<Passage> {
        val raw = prefs.getString("custom_passages_json", null) ?: return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { idx ->
            val o = arr.getJSONObject(idx)
            Passage(
                id = o.getString("id"),
                title = o.getString("title"),
                grade = o.getInt("grade"),
                lang = Lang.fromCode(o.getString("lang")),
                text = o.getString("text"),
                isCustom = true
            )
        }
    }

    fun addCustomPassage(title: String, grade: Int, lang: Lang, text: String): Passage {
        val p = Passage(
            id = "custom-${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { "Custom Passage" },
            grade = grade.coerceIn(1, 7),
            lang = lang,
            text = text.trim(),
            isCustom = true
        )
        val all = customPassages() + p
        val arr = JSONArray()
        all.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("grade", item.grade)
                put("lang", item.lang.code)
                put("text", item.text)
            })
        }
        prefs.edit().putString("custom_passages_json", arr.toString()).apply()
        return p
    }

    fun allPassages(lang: Lang): List<Passage> =
        (ContentBank.builtInPassages + customPassages()).filter { it.lang == lang }

    fun sessions(studentId: String? = null): List<SessionRecord> {
        val raw = prefs.getString("sessions_json", null) ?: return emptyList()
        val arr = JSONArray(raw)
        val all = (0 until arr.length()).map { idx ->
            val o = arr.getJSONObject(idx)
            SessionRecord(
                id = o.getString("id"),
                studentId = o.getString("studentId"),
                studentName = o.getString("studentName"),
                passageId = o.getString("passageId"),
                passageTitle = o.getString("passageTitle"),
                grade = o.getInt("grade"),
                langCode = o.getString("langCode"),
                standardWcpm = o.getInt("standardWcpm"),
                activeWcpm = o.getInt("activeWcpm"),
                accuracy = o.getInt("accuracy"),
                retellTotal = if (o.isNull("retellTotal")) null else o.getInt("retellTotal"),
                literalCorrect = if (o.isNull("literalCorrect")) null else o.getBoolean("literalCorrect"),
                inferenceCorrect = if (o.isNull("inferenceCorrect")) null else o.getBoolean("inferenceCorrect"),
                profile = o.getString("profile"),
                stars = o.getInt("stars"),
                points = o.getInt("points"),
                durationSec = o.getInt("durationSec"),
                timestamp = o.getLong("timestamp")
            )
        }
        return if (studentId == null) all else all.filter { it.studentId == studentId }
    }

    fun saveSession(record: SessionRecord) {
        val all = sessions() + record
        val arr = JSONArray()
        all.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("studentId", r.studentId)
                put("studentName", r.studentName)
                put("passageId", r.passageId)
                put("passageTitle", r.passageTitle)
                put("grade", r.grade)
                put("langCode", r.langCode)
                put("standardWcpm", r.standardWcpm)
                put("activeWcpm", r.activeWcpm)
                put("accuracy", r.accuracy)
                put("retellTotal", r.retellTotal ?: JSONObject.NULL)
                put("literalCorrect", r.literalCorrect ?: JSONObject.NULL)
                put("inferenceCorrect", r.inferenceCorrect ?: JSONObject.NULL)
                put("profile", r.profile)
                put("stars", r.stars)
                put("points", r.points)
                put("durationSec", r.durationSec)
                put("timestamp", r.timestamp)
            })
        }
        prefs.edit().putString("sessions_json", arr.toString()).apply()
    }

    fun attemptsForPassage(studentId: String, passageId: String): Int =
        sessions(studentId).count { it.passageId == passageId }

    fun totalPoints(studentId: String): Int =
        sessions(studentId).sumOf { it.points }

    fun bestWcpm(studentId: String): Int =
        sessions(studentId).maxOfOrNull { it.standardWcpm } ?: 0

    fun weeklySummary(studentId: String, nowMs: Long = System.currentTimeMillis()): WeeklySummary {
        val weekAgo = nowMs - 7L * 24L * 60L * 60L * 1000L
        val recent = sessions(studentId).filter { it.timestamp >= weekAgo }.sortedBy { it.timestamp }
        if (recent.isEmpty()) return WeeklySummary(0, 0, 0, 0, 0, 0, 0)
        val totalSec = recent.sumOf { it.durationSec }
        val minutes = ((totalSec + 59) / 60).coerceAtLeast(1)
        val avgAcc = recent.map { it.accuracy }.average().toInt()
        val best = recent.maxOf { it.standardWcpm }
        val change = recent.last().standardWcpm - recent.first().standardWcpm
        val stars = recent.sumOf { it.stars }
        val strong = recent.count { (it.retellTotal ?: -1) >= 9 }
        return WeeklySummary(recent.size, minutes, avgAcc, best, change, stars, strong)
    }

    fun exportCsvFile(context: Context): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "vaaniread_class_report.csv")
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Date,Student,Class,Language,Passage,StandardWCPM,ActiveWCPM,AccuracyPct,RetellOutOf12,LiteralQ,InferenceQ,Diagnosis,Stars")
        for (r in sessions().sortedByDescending { it.timestamp }) {
            fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
            sb.appendLine(
                listOf(
                    esc(fmt.format(Date(r.timestamp))),
                    esc(r.studentName),
                    r.grade.toString(),
                    r.langCode,
                    esc(r.passageTitle),
                    r.standardWcpm.toString(),
                    r.activeWcpm.toString(),
                    r.accuracy.toString(),
                    r.retellTotal?.toString() ?: "",
                    r.literalCorrect?.toString() ?: "",
                    r.inferenceCorrect?.toString() ?: "",
                    esc(r.profile),
                    r.stars.toString()
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun deleteAllData() {
        prefs.edit().clear().apply()
    }
}