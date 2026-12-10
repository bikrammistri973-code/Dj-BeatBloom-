package com.bk.djapp

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.Equalizer
import android.os.Handler
import android.os.Looper

class DeckPlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var loopStart = -1
    private var loopEnd = -1

    var volume = 1f
        set(value) {
            field = value.coerceIn(0f, 1f)
            player?.setVolume(field, field)
        }

    var speed = 1f
        private set

    var baseBpm = 120f
    var title = ""
        private set

    val audioSessionId: Int get() = player?.audioSessionId ?: 0
    val isPlaying: Boolean get() = player?.isPlaying == true
    val currentBpm: Float get() = baseBpm * speed

    fun load(song: Song) {
        release()
        title = song.title
        player = MediaPlayer.create(context, song.uri)
        player?.setVolume(volume, volume)
        setupEq()
        speed = 1f
    }

    private fun setupEq() {
        val id = player?.audioSessionId ?: return
        try {
            equalizer = Equalizer(0, id).apply { enabled = true }
        } catch (e: Exception) {
            equalizer = null
        }
    }

    // band: 0 = bass, 1 = mid, 2 = high. level: 0 to 100, 50 is flat
    fun setEq(band: Int, level: Int) {
        val eq = equalizer ?: return
        val range = eq.bandLevelRange
        val min = range[0].toInt()
        val max = range[1].toInt()
        val count = eq.numberOfBands.toInt()
        val target = when (band) {
            0 -> 0
            1 -> count / 2
            else -> count - 1
        }
        val value = min + (max - min) * level / 100
        eq.setBandLevel(target.toShort(), value.toShort())
    }

    fun play() {
        player?.start()
        handler.removeCallbacks(loopCheck)
        handler.post(loopCheck)
    }

    fun pause() {
        player?.pause()
    }

    fun setSpeed(s: Float) {
        speed = s.coerceIn(0.5f, 2f)
        val p = player ?: return
        val wasPlaying = p.isPlaying
        p.playbackParams = PlaybackParams().setSpeed(speed)
        if (!wasPlaying && p.isPlaying) p.pause()
    }

    fun syncTo(other: DeckPlayer) {
        if (baseBpm > 0f && other.currentBpm > 0f) {
            setSpeed(other.currentBpm / baseBpm)
        }
    }

    fun loopBeats(beats: Int) {
        val p = player ?: return
        val beatMs = (60000f / currentBpm).toInt()
        loopStart = p.currentPosition
        loopEnd = loopStart + beatMs * beats
    }

    fun exitLoop() {
        loopStart = -1
        loopEnd = -1
    }

    private val loopCheck = object : Runnable {
        override fun run() {
            val p = player ?: return
            if (loopEnd > 0 && p.currentPosition >= loopEnd) p.seekTo(loopStart)
            if (p.isPlaying) handler.postDelayed(this, 10)
        }
    }

    fun release() {
        handler.removeCallbacks(loopCheck)
        equalizer?.release()
        equalizer = null
        player?.release()
        player = null
    }
}
