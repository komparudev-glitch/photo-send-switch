package app.photosendswitch

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var button: Button
    private lateinit var source: Button
    private lateinit var retention: Button
    private lateinit var outbox: TextView

    private val keepChoices = listOf(0 to R.string.keep, 1 to R.string.one_day, 7 to R.string.seven_days)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = text(20f)
        button = Button(this).apply { textSize = 24f }
        source = Button(this).apply { isAllCaps = false }
        retention = Button(this).apply { isAllCaps = false }
        outbox = text(14f)
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(status)
            addView(button, LinearLayout.LayoutParams(600, 300))
            addView(source, wideButton())
            addView(retention, wideButton())
            addView(outbox)
        })
    }

    private fun wideButton() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
    ).apply { setMargins(48, 32, 48, 0) }

    private fun text(size: Float) = TextView(this).apply {
        textSize = size
        gravity = Gravity.CENTER
        setPadding(48, 48, 48, 48)
    }

    override fun onResume() {
        super.onResume()
        refresh()
        if (Environment.isExternalStorageManager()) {
            SyncJob.schedule(applicationContext)
            syncNow()
        }
    }

    private fun syncNow() {
        thread { Syncer.run(applicationContext) }
    }

    private fun refresh() {
        val allowed = Environment.isExternalStorageManager()
        val visibility = if (allowed) View.VISIBLE else View.GONE
        source.visibility = visibility
        retention.visibility = visibility
        outbox.visibility = visibility
        if (!allowed) {
            status.setText(R.string.need_access)
            button.setText(R.string.open_settings)
            button.setOnClickListener {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName"),
                    )
                )
            }
            return
        }
        val store = Store(this)
        val on = store.isOn
        status.setText(if (on) R.string.status_on else R.string.status_off)
        button.setText(if (on) R.string.turn_off else R.string.turn_on)
        button.setOnClickListener {
            store.setOn(!on)
            refresh()
            syncNow()
        }
        source.text = getString(R.string.source, store.source)
        source.setOnClickListener { chooseSource(store) }
        val label = keepChoices.first { it.first == store.keepDays }.second
        retention.text = getString(R.string.retention, getString(label))
        retention.setOnClickListener { chooseRetention(store) }
        outbox.text = getString(R.string.outbox, Syncer.outbox.name)
    }

    private fun chooseSource(store: Store) {
        val folders = (Syncer.sourceCandidates() + store.source).distinct().sorted()
        AlertDialog.Builder(this)
            .setItems(folders.toTypedArray()) { _, which ->
                store.source = folders[which]
                refresh()
                syncNow()
            }
            .show()
    }

    private fun chooseRetention(store: Store) {
        val labels = keepChoices.map { getString(it.second) }.toTypedArray()
        AlertDialog.Builder(this)
            .setItems(labels) { _, which ->
                val days = keepChoices[which].first
                if (days == 0) apply(store, days) else confirmDeletion(store, days)
            }
            .show()
    }

    private fun confirmDeletion(store: Store, days: Int) {
        AlertDialog.Builder(this)
            .setMessage(R.string.retention_warning)
            .setPositiveButton(R.string.ok) { _, _ -> apply(store, days) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun apply(store: Store, days: Int) {
        store.keepDays = days
        refresh()
        syncNow()
    }
}
