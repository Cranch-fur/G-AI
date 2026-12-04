package com.gai.assistant.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.gai.assistant.ui.AssistActivity
import com.gai.assistant.R
import com.gai.assistant.util.QuickActions

/** Quick Settings tile that opens the ask panel. */
class AskTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            // The manifest label is resolved in the system language; use the app's language.
            label = QuickActions.appLocaleContext(this@AskTileService).getString(R.string.ask_g_ai)
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, AssistActivity::class.java)
            .setAction(AssistActivity.ACTION_ASK)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            val pi = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
