package com.helium.musicplayer.player

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.helium.musicplayer.HeliumApplication

/**
 * Android Quick Settings Tile ("恢复播放") allowing one-tap playback resume or pause
 * directly from the notification shade without opening the app.
 */
class PlaybackTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val app = application as? HeliumApplication ?: return
        app.container.playbackController.toggleOrResumeFromTile {
            refreshTileState()
        }
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        val app = application as? HeliumApplication
        val playback = app?.container?.playbackController?.state?.value
        val current = playback?.currentTrack
        val isPlaying = playback?.isPlaying == true

        tile.state = when {
            isPlaying -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.label = if (isPlaying) "正在播放" else "恢复播放"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            tile.subtitle = current?.title ?: "Helium Music"
        }
        tile.updateTile()
    }
}
