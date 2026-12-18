package app.moodlog.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** JSON (round-trippable backup) and CSV (spreadsheet-friendly) export. */
object BackupCodec {
    private const val FORMAT_VERSION = 1

    fun toJson(entries: List<MoodEntry>): String {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("rating", e.rating)
                    .put("note", e.note)
                    .put("emotion", e.emotion)
                    .put("tags", e.tags)
                    .put("timestamp", e.timestamp)
                    .put("updatedAt", e.updatedAt)
            )
        }
        return JSONObject()
            .put("app", "MoodLog")
            .put("version", FORMAT_VERSION)
            .put("entries", arr)
            .toString(2)
    }

    fun fromJson(text: String): List<MoodEntry> {
        val root = JSONObject(text)
        val arr = root.getJSONArray("entries")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            MoodEntry(
                id = o.getString("id"),
                rating = o.getInt("rating").coerceIn(1, 10),
                note = o.optString("note", ""),
                emotion = o.optString("emotion", ""),
                tags = o.optString("tags", ""),
                timestamp = o.getLong("timestamp"),
                updatedAt = o.optLong("updatedAt", o.getLong("timestamp")),
            )
        }
    }

    fun toCsv(entries: List<MoodEntry>): String {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())
        val sb = StringBuilder("date,rating,emotion,tags,note\n")
        entries.sortedBy { it.timestamp }.forEach { e ->
            sb.append(fmt.format(Instant.ofEpochMilli(e.timestamp))).append(',')
                .append(e.rating).append(',')
                .append(csv(e.emotion.replace("/", " > "))).append(',')
                .append(csv(e.tags.replace(",", "; "))).append(',')
                .append(csv(e.note)).append('\n')
        }
        return sb.toString()
    }

    private fun csv(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
