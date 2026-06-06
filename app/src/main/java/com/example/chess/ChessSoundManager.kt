package com.example.chess

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

object ChessSoundManager {
    private const val SAMPLE_RATE = 16000

    fun playSound(type: SoundType) {
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val buffer = when (type) {
                    SoundType.MOVE -> generateMoveSound()
                    SoundType.CAPTURE -> generateCaptureSound()
                    SoundType.CHECK -> generateCheckSound()
                    SoundType.UNDO -> generateUndoSound()
                    SoundType.GAME_OVER -> generateGameOverSound()
                    SoundType.ERROR -> generateErrorSound()
                }
                
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                
                val durationMs = (buffer.size * 1000L) / SAMPLE_RATE
                delay(durationMs + 100L)
                try {
                    audioTrack.stop()
                } catch (e: Exception) {}
                try {
                    audioTrack.release()
                } catch (e: Exception) {}
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    enum class SoundType {
        MOVE, CAPTURE, CHECK, UNDO, GAME_OVER, ERROR
    }

    private fun generateMoveSound(): ShortArray {
        val duration = 0.08f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / SAMPLE_RATE
            val progress = t / duration
            val freq = 380f - 200f * progress
            val envelope = (1.0f - progress) * (1.0f - progress)
            samples[i] = (sin(2.0 * Math.PI * freq * t) * envelope * 24000).toInt().toShort()
        }
        return samples
    }

    private fun generateCaptureSound(): ShortArray {
        val duration = 0.12f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / SAMPLE_RATE
            val progress = t / duration
            val freq = 280f - 160f * progress
            val envelope = (1.1f - progress) * (1.1f - progress) * (1.1f - progress)
            val noise = (Math.random() * 2.0 - 1.0) * 0.12f
            val wave = sin(2.0 * Math.PI * freq * t) + noise
            samples[i] = (wave * envelope * 22000).toInt().coerceIn(-32768, 32767).toShort()
        }
        return samples
    }

    private fun generateCheckSound(): ShortArray {
        val duration = 0.25f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(numSamples)
        val halfSamples = numSamples / 2
        val gap = (SAMPLE_RATE * 0.03f).toInt()
        
        for (i in 0 until numSamples) {
            if (i in (halfSamples - gap)..(halfSamples + gap)) {
                samples[i] = 0
                continue
            }
            val t = i.toFloat() / SAMPLE_RATE
            val segmentT = if (i < halfSamples) t else t - (halfSamples.toFloat() / SAMPLE_RATE)
            val segmentProgress = if (i < halfSamples) i.toFloat() / halfSamples else (i - halfSamples).toFloat() / halfSamples
            val envelope = 1.0f - segmentProgress
            samples[i] = (sin(2.0 * Math.PI * 620.0 * segmentT) * envelope * 20000).toInt().toShort()
        }
        return samples
    }

    private fun generateUndoSound(): ShortArray {
        val duration = 0.15f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / SAMPLE_RATE
            val progress = t / duration
            val freq = 180f + 200f * progress
            val envelope = sin(progress * Math.PI)
            samples[i] = (sin(2.0 * Math.PI * freq * t) * envelope * 20000).toInt().toShort()
        }
        return samples
    }

    private fun generateGameOverSound(): ShortArray {
        val duration = 0.6f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(numSamples)
        val numNotes = 4
        val samplesPerNote = numSamples / numNotes
        val freqs = doubleArrayOf(261.63, 329.63, 392.00, 523.25)
        
        for (note in 0 until numNotes) {
            val f = freqs[note]
            val offset = note * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val absoluteIdx = offset + i
                val t = absoluteIdx.toFloat() / SAMPLE_RATE
                val noteT = i.toFloat() / SAMPLE_RATE
                val noteProgress = i.toFloat() / samplesPerNote
                val envelope = 1.0f - noteProgress * 0.7f
                samples[absoluteIdx] = (sin(2.0 * Math.PI * f * noteT) * envelope * 18000).toInt().toShort()
            }
        }
        return samples
    }

    private fun generateErrorSound(): ShortArray {
        val duration = 0.15f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / SAMPLE_RATE
            val progress = t / duration
            val envelope = 1.0f - progress
            val wave = sin(2.0 * Math.PI * 130.0 * t) + sin(2.0 * Math.PI * 135.0 * t)
            samples[i] = (wave * 0.5 * envelope * 18000).toInt().toShort()
        }
        return samples
    }
}
