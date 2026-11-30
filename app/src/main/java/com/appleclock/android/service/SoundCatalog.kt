package com.appleclock.android.service

import android.content.Context
import android.media.RingtoneManager
import com.appleclock.android.data.model.SoundOption

object SoundCatalog {

    fun loadAlarmSounds(context: Context, includeStopPlaying: Boolean = false): List<SoundOption> {
        val options = mutableListOf<SoundOption>()
        val defaultAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.toString()
        options.add(SoundOption(title = "Default Alarm", uri = defaultAlarmUri))

        runCatching {
            val manager = RingtoneManager(context).apply {
                setType(RingtoneManager.TYPE_ALARM)
            }
            val cursor = manager.cursor
            val seen = mutableSetOf<String>()
            while (cursor.moveToNext()) {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: continue
                val uri = manager.getRingtoneUri(cursor.position)?.toString() ?: continue
                if (seen.add(title)) {
                    options.add(SoundOption(title = title, uri = uri))
                }
            }
            cursor.close()
        }

        if (includeStopPlaying) {
            options.add(
                SoundOption(
                    title = "Stop Playing",
                    uri = null,
                    isStopPlaying = true
                )
            )
        }
        return options
    }
}
