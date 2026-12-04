package app.photosendswitch

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlin.concurrent.thread

class ToggleTile : TileService() {
    override fun onStartListening() = refresh()

    override fun onClick() {
        val store = Store(this)
        store.setOn(!store.isOn)
        refresh()
        SyncJob.schedule(applicationContext)
        thread { Syncer.run(applicationContext) }
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val on = Store(this).isOn
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = getString(if (on) R.string.on else R.string.off)
        tile.updateTile()
    }
}
