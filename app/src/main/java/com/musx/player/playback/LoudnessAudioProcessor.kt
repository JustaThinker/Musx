package com.musx.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.musx.player.playback.audio.AudioBlock
import com.musx.player.playback.audio.PcmBoundary
import com.musx.player.playback.audio.PcmEncoding
import java.nio.ByteOrder

/**
 * [BaseAudioProcessor] adapter that feeds the ExoPlayer DSP chain through
 * [LoudnessProcessor], which does loudness normalisation and peak limiting in
 * float32.  Only PCM-16 stereo is accepted — the same constraint the other Musx
 * processors impose — and the input is decoded to float, processed in-place,
 * then re-encoded as PCM-16 before it leaves.
 *
 * Wire [loudnessProcessor.enabled] to [PreferencesRepository.loudnessNormalization]
 * in [PlaybackService]; when disabled the processor copies the input unmodified.
 */
@UnstableApi
class LoudnessAudioProcessor(
    val loudnessProcessor: LoudnessProcessor = LoudnessProcessor(),
) : BaseAudioProcessor() {

    private var channelCount = 0
    private var sampleRate = 0
    private var block = AudioBlock(channelCount = 2, capacityFrames = BLOCK_CAPACITY_FRAMES)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT ||
            inputAudioFormat.channelCount < 1
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        channelCount = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate
        if (block.channelCount != channelCount) {
            block = AudioBlock(channelCount = channelCount, capacityFrames = BLOCK_CAPACITY_FRAMES)
        }
        loudnessProcessor.configure(sampleRate, channelCount)
        return inputAudioFormat
    }

    override fun onFlush() {
        loudnessProcessor.flush()
    }

    override fun onReset() {
        loudnessProcessor.reset()
        channelCount = 0
        sampleRate = 0
    }

    override fun queueInput(inputBuffer: java.nio.ByteBuffer) {
        val bytesPerFrame = BYTES_PER_SAMPLE * channelCount
        if (bytesPerFrame == 0) return

        val frameCount = inputBuffer.remaining() / bytesPerFrame
        if (frameCount == 0) return

        val outputBuffer = replaceOutputBuffer(frameCount * bytesPerFrame)

        if (!loudnessProcessor.enabled) {
            // Bypass: copy audio through unmodified
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        val invScale = 1.0f / 32768.0f
        var remaining = frameCount
        while (remaining > 0) {
            val chunkFrames = minOf(remaining, BLOCK_CAPACITY_FRAMES)
            val totalSamples = chunkFrames * channelCount

            // Decode PCM-16 → float
            val samples = block.samples
            for (i in 0 until totalSamples) {
                samples[i] = inputBuffer.short.toFloat() * invScale
            }
            block.reset(chunkFrames)

            // Apply loudness normalisation + limiting
            loudnessProcessor.process(block)

            // Encode float → PCM-16
            for (i in 0 until totalSamples) {
                outputBuffer.putShort(PcmBoundary.clamp16FromFloat(samples[i]))
            }

            remaining -= chunkFrames
        }

        outputBuffer.flip()
    }

    private companion object {
        private const val BYTES_PER_SAMPLE = 2 // PCM-16
        /** Process up to this many frames per inner loop to keep stack allocations small. */
        private const val BLOCK_CAPACITY_FRAMES = 2048
    }
}
