package app.photosendswitch

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Android に依存しない判定ロジック． */
object Rules {
    const val DAY_MILLIS = 24L * 60 * 60 * 1000

    /** オンだった期間．end が null なら今もオン． */
    data class Span(val start: Long, val end: Long?)

    private val NAME = Regex("""^(\d{8}_\d{6}).*""")
    private val OFFSET = Regex("""[+-]\d{2}:\d{2}""")

    fun isPhoto(name: String): Boolean =
        !name.startsWith(".") &&
            name.substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "heic", "dng")

    private fun parse(text: String, pattern: String, zone: TimeZone): Long? {
        val format = SimpleDateFormat(pattern, Locale.US).apply {
            isLenient = false
            timeZone = zone
        }
        return format.parse(text, ParsePosition(0))?.time
    }

    /** EXIF の撮影日時．offset("+09:00" など)が無ければ端末の時間帯とみなす． */
    fun timeFromExif(dateTime: String?, offset: String?): Long? {
        if (dateTime == null) return null
        val zone = if (offset != null && OFFSET.matches(offset)) TimeZone.getTimeZone("GMT$offset")
        else TimeZone.getDefault()
        return parse(dateTime, "yyyy:MM:dd HH:mm:ss", zone)
    }

    /** 20261204_153012.jpg の形のファイル名(端末の時間帯)． */
    fun timeFromName(name: String): Long? {
        val text = NAME.matchEntire(name)?.groupValues?.get(1) ?: return null
        return parse(text, "yyyyMMdd_HHmmss", TimeZone.getDefault())
    }

    /** 撮影時刻は秒単位のことがあるので，期間の開始も秒に切り捨てて比べる． */
    fun takenWhileOn(taken: Long, spans: List<Span>): Boolean =
        spans.any { taken >= it.start / 1000 * 1000 && (it.end == null || taken < it.end) }

    fun expired(timerStart: Long, now: Long, keepDays: Int): Boolean =
        keepDays > 0 && timerStart > 0 && now - timerStart >= keepDays * DAY_MILLIS
}
