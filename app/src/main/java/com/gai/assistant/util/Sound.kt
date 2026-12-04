package com.gai.assistant.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.gai.assistant.data.OpenSound
import com.gai.assistant.sound.Tones

/** Plays the panel-open sound. Silent when the phone is on silent/vibrate (unless [force]). */
object OpenSoundPlayer {
    fun play(context: Context, sound: OpenSound, force: Boolean = false) {
        val pcm = Tones.pcm(sound) ?: return
        val am = context.getSystemService(AudioManager::class.java)
        if (!force && am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        Thread {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(Tones.RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(pcm.size * 1000L / Tones.RATE + 100)
                track.release()
            }
        }.apply { isDaemon = true }.start()
    }
}
