package app.photosendswitch

import android.content.Context

/** オン・オフの履歴と，コピーした写真の記録． */
class Store(context: Context) {
    companion object {
        const val DEFAULT_SOURCE = "DCIM/Camera"
    }

    private val prefs = context.getSharedPreferences("state", Context.MODE_PRIVATE)
    private val copies = context.getSharedPreferences("copies", Context.MODE_PRIVATE)

    val spans: List<Rules.Span>
        get() = prefs.getString("spans", "")!!.lines().filter { it.isNotBlank() }.map {
            val (start, end) = it.split(",")
            Rules.Span(start.toLong(), end.toLongOrNull())
        }

    val isOn: Boolean get() = spans.lastOrNull()?.let { it.end == null } ?: false

    fun setOn(on: Boolean, now: Long = System.currentTimeMillis()) {
        if (on == isOn) return
        val next = if (on) spans + Rules.Span(now, null)
        else spans.dropLast(1) + spans.last().copy(end = now)
        prefs.edit()
            .putString("spans", next.joinToString("\n") { "${it.start},${it.end ?: ""}" })
            .commit()
    }

    /** 撮影元のフォルダ(内部ストレージからの相対パス)． */
    var source: String
        get() = prefs.getString("source", DEFAULT_SOURCE)!!
        set(value) { prefs.edit().putString("source", value).apply() }

    /** コピーを消すまでの日数．0 は消さない． */
    var keepDays: Int
        get() = prefs.getInt("keepDays", 0)
        set(value) { prefs.edit().putInt("keepDays", value).apply() }

    /** 値は削除までの時間を数え始めた時刻．0 はまだ Wi-Fi につながっていない． */
    fun wasCopied(name: String) = copies.contains(name)
    fun timerStart(name: String) = copies.getLong(name, 0L)
    fun record(name: String, timerStart: Long) {
        copies.edit().putLong(name, timerStart).commit()
    }
}
