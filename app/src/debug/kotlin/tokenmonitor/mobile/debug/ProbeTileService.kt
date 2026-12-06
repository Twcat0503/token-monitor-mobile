package tokenmonitor.mobile.debug

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog

/** Debug-only Quick Settings tile with synthetic text, to see whether a launcher's tile editor offers it. */
class ProbeTileService : TileService() {
    override fun onStartListening() {
        val tile = qsTile ?: return
        tile.state = Tile.STATE_ACTIVE
        tile.label = "TMM probe"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = "58% left"
        tile.updateTile()
        AppLog.i(LogArea.Surface, "probe tile listening")
    }

    override fun onClick() {
        AppLog.i(LogArea.Surface, "probe tile clicked")
    }
}
