package app.photosendswitch

import android.content.Context
import android.media.ExifInterface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.util.Log
import java.io.File
import java.io.IOException

object Syncer {
    private const val TAG = "PhotoSendSwitch"

    private val storage: File
        get() = Environment.getExternalStorageDirectory()

    /** 同期アプリで共有するフォルダ． */
    val outbox: File
        get() = File(storage, "PhotoSend")

    /** 撮影元に選べるフォルダ(DCIM と Pictures の直下で，写真があるもの)． */
    fun sourceCandidates(): List<String> =
        listOf("DCIM", "Pictures").flatMap { parent ->
            File(storage, parent).listFiles().orEmpty()
                .filter { dir -> dir.isDirectory && dir.list().orEmpty().any(Rules::isPhoto) }
                .map { "$parent/${it.name}" }
        }.sorted()

    @Synchronized
    fun run(context: Context) {
        if (!Environment.isExternalStorageManager()) return
        val store = Store(context)
        outbox.mkdirs()
        // ギャラリーに表示させない
        runCatching { File(outbox, ".nomedia").createNewFile() }
        copyNew(store)
        cleanUp(store, onWifi(context))
    }

    private fun copyNew(store: Store) {
        val spans = store.spans
        val earliest = spans.firstOrNull()?.start ?: return
        val files = File(storage, store.source).listFiles() ?: return
        for (file in files) {
            val name = file.name
            if (!file.isFile || !Rules.isPhoto(name) || store.wasCopied(name)) continue
            // 初めてオンにするより前から変わっていないファイルは，中身を読まずに飛ばす
            if (file.lastModified() < earliest - Rules.DAY_MILLIS) continue
            if (!Rules.takenWhileOn(takenAt(file), spans)) continue

            // この名前の一時ファイルは Syncthing が無視する
            val temp = File(outbox, ".syncthing.$name.tmp")
            try {
                file.copyTo(temp, overwrite = true)
                temp.setLastModified(file.lastModified())
                if (temp.renameTo(File(outbox, name))) store.record(name, 0L)
            } catch (e: IOException) {
                Log.w(TAG, "copy failed: $name", e)
                temp.delete()
            }
        }
    }

    /** EXIF，ファイル名，更新日時の順に撮影時刻を調べる． */
    private fun takenAt(file: File): Long {
        val exif = try {
            ExifInterface(file.path)
        } catch (e: IOException) {
            null
        }
        return Rules.timeFromExif(
            exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
            exif?.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL),
        ) ?: Rules.timeFromName(file.name) ?: file.lastModified()
    }

    /** 消すのは outbox の中の，このアプリがコピーしたファイルだけ． */
    private fun cleanUp(store: Store, wifi: Boolean) {
        val keepDays = store.keepDays
        if (keepDays == 0) return
        val now = System.currentTimeMillis()
        for (file in outbox.listFiles() ?: return) {
            val name = file.name
            if (!file.isFile || !store.wasCopied(name)) continue
            val start = store.timerStart(name)
            if (start == 0L) {
                if (wifi) store.record(name, now)
            } else if (Rules.expired(start, now, keepDays)) {
                file.delete()
            }
        }
    }

    private fun onWifi(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
