package com.thandapanda.lockedin

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

// Focus sounds generated on the phone (no internet, no audio files).
object Sound {
    @Volatile
    var current = "off"

    @Volatile
    private var gen = 0

    fun play(kind: String) {
        stop()
        if (kind == "off") return
        current = kind
        val my = gen
        val t = Thread { loop(kind, my) }
        t.isDaemon = true
        t.start()
    }

    fun stop() {
        gen++
        current = "off"
    }

    private fun loop(kind: String, my: Int) {
        val rate = 22050
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf, 8192))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track.play()

        val rnd = java.util.Random()
        val buf = ShortArray(2048)
        var brown = 0.0
        var lp = 0.0
        var drop = 0.0
        var t = 0.0
        try {
            while (gen == my) {
                var i = 0
                while (i < buf.size) {
                    val white = rnd.nextDouble() * 2 - 1
                    val l: Double
                    val r: Double
                    when (kind) {
                        "white" -> {
                            l = white * 0.25
                            r = l
                        }
                        "brown" -> {
                            brown = (brown + 0.02 * white) / 1.02
                            l = brown * 6.0
                            r = l
                        }
                        "rain" -> {
                            lp += 0.15 * (white - lp)
                            val hp = white - lp
                            if (rnd.nextDouble() < 0.0008) drop = 0.6
                            drop *= 0.994
                            l = hp * 0.2 + drop * (rnd.nextDouble() - 0.5)
                            r = l
                        }
                        "space" -> {
                            brown = (brown + 0.02 * white) / 1.02
                            val pad = (sin(2 * PI * 110.0 * t) + 0.6 * sin(2 * PI * 164.8 * t)) *
                                0.05 * (0.6 + 0.4 * sin(2 * PI * 0.07 * t))
                            l = brown * 3.0 + pad
                            r = brown * 3.0 + pad * 0.9
                        }
                        else -> { // binaural: 10 Hz difference between ears (use headphones)
                            l = sin(2 * PI * 200.0 * t) * 0.25
                            r = sin(2 * PI * 210.0 * t) * 0.25
                        }
                    }
                    t += 1.0 / rate
                    buf[i++] = (l.coerceIn(-1.0, 1.0) * 12000).toInt().toShort()
                    buf[i++] = (r.coerceIn(-1.0, 1.0) * 12000).toInt().toShort()
                }
                track.write(buf, 0, buf.size)
            }
        } finally {
            try {
                track.stop()
            } catch (_: Exception) {
            }
            track.release()
        }
    }
}
