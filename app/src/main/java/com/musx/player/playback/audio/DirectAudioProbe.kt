package com.musx.player.playback.audio

import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.os.Build
import androidx.annotation.RequiresApi

object DirectAudioProbe {

    data class DirectSupport(
        val isDirectSupported: Boolean,
        val isOffloadSupported: Boolean,
        val supportsFloat: Boolean,
        val supportsPcm24: Boolean,
        val supportsPcm32: Boolean = false,
        val supportsPcm16: Boolean,
        val maxSampleRateHz: Int? = null,
        val directProfiles: List<DirectProfileInfo> = emptyList(),
        val description: String,
    ) {
        companion object {
            val NONE = DirectSupport(
                isDirectSupported = false,
                isOffloadSupported = false,
                supportsFloat = false,
                supportsPcm24 = false,
                supportsPcm32 = false,
                supportsPcm16 = false,
                maxSampleRateHz = null,
                description = "Standard AudioFlinger mixer",
            )
        }
    }

    data class DirectProfileInfo(
        val format: Int,
        val sampleRates: List<Int>,
        val channelMasks: List<Int>,
    )

    fun probeDirectSupport(
        audioManager: AudioManager?,
        sampleRateHz: Int = 48_000,
        channelCount: Int = 2,
        activeDevice: AudioDeviceInfo? = null,
    ): DirectSupport {
        val deviceEncodings = activeDevice?.encodings?.toSet().orEmpty()
        val deviceRates = activeDevice?.sampleRates?.toList().orEmpty()
        val devFloat = AudioFormat.ENCODING_PCM_FLOAT in deviceEncodings
        val devPcm24 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            AudioFormat.ENCODING_PCM_24BIT_PACKED in deviceEncodings
        val devPcm32 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            AudioFormat.ENCODING_PCM_32BIT in deviceEncodings
        val devPcm16 = AudioFormat.ENCODING_PCM_16BIT in deviceEncodings
        val maxRate = deviceRates.maxOrNull()?.takeIf { it > 0 }

        if (audioManager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (activeDevice == null) return DirectSupport.NONE
            val formats = buildFormatLabels(devFloat, devPcm32, devPcm24, devPcm16)
            val desc = buildString {
                if (formats.isNotEmpty()) {
                    append(formats.joinToString("/"))
                } else {
                    append("PCM 16-bit")
                }
                if (maxRate != null) append(" · ${formatRateKhz(maxRate)}")
            }
            return DirectSupport(
                isDirectSupported = false,
                isOffloadSupported = false,
                supportsFloat = devFloat,
                supportsPcm24 = devPcm24,
                supportsPcm32 = devPcm32,
                supportsPcm16 = devPcm16,
                maxSampleRateHz = maxRate,
                description = desc,
            )
        }

        return try {
            probeDirectSupportApi33(
                audioManager = audioManager,
                sampleRateHz = sampleRateHz,
                channelCount = channelCount,
                activeDevice = activeDevice,
                devFloat = devFloat,
                devPcm24 = devPcm24,
                devPcm32 = devPcm32,
                devPcm16 = devPcm16,
                maxRate = maxRate,
            )
        } catch (_: Throwable) {
            DirectSupport.NONE
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun probeDirectSupportApi33(
        audioManager: AudioManager,
        sampleRateHz: Int,
        channelCount: Int,
        activeDevice: AudioDeviceInfo?,
        devFloat: Boolean,
        devPcm24: Boolean,
        devPcm32: Boolean,
        devPcm16: Boolean,
        maxRate: Int?,
    ): DirectSupport {
        val channelMask = if (channelCount == 1) {
            AudioFormat.CHANNEL_OUT_MONO
        } else {
            AudioFormat.CHANNEL_OUT_STEREO
        }

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val directProfilesList = mutableListOf<DirectProfileInfo>()
        try {
            val profiles = audioManager.getDirectProfilesForAttributes(attributes)
            for (p in profiles) {
                directProfilesList.add(
                    DirectProfileInfo(
                        format = p.format,
                        sampleRates = p.sampleRates.toList(),
                        channelMasks = p.channelMasks.toList(),
                    ),
                )
            }
        } catch (_: Throwable) {
        }

        val floatSupport = checkDirectPlayback(audioManager, AudioFormat.ENCODING_PCM_FLOAT, sampleRateHz, channelMask, attributes)
        val pcm24Support = checkDirectPlayback(audioManager, AudioFormat.ENCODING_PCM_24BIT_PACKED, sampleRateHz, channelMask, attributes)
        val pcm32Support = checkDirectPlayback(audioManager, AudioFormat.ENCODING_PCM_32BIT, sampleRateHz, channelMask, attributes)
        val pcm16Support = checkDirectPlayback(audioManager, AudioFormat.ENCODING_PCM_16BIT, sampleRateHz, channelMask, attributes)

        val supportsFloatDirect = floatSupport != AudioManager.DIRECT_PLAYBACK_NOT_SUPPORTED
        val supportsPcm24Direct = pcm24Support != AudioManager.DIRECT_PLAYBACK_NOT_SUPPORTED
        val supportsPcm32Direct = pcm32Support != AudioManager.DIRECT_PLAYBACK_NOT_SUPPORTED
        val supportsPcm16Direct = pcm16Support != AudioManager.DIRECT_PLAYBACK_NOT_SUPPORTED

        val anyDirect = supportsFloatDirect || supportsPcm24Direct || supportsPcm32Direct || supportsPcm16Direct
        val anyOffload = listOf(floatSupport, pcm24Support, pcm32Support, pcm16Support)
            .any { (it and AudioManager.DIRECT_PLAYBACK_OFFLOAD_SUPPORTED) != 0 }

        val effectiveFloat = if (activeDevice != null && activeDevice.encodings.isNotEmpty()) {
            devFloat || supportsFloatDirect
        } else {
            supportsFloatDirect
        }
        val effectivePcm24 = if (activeDevice != null && activeDevice.encodings.isNotEmpty()) {
            devPcm24 || supportsPcm24Direct
        } else {
            supportsPcm24Direct
        }
        val effectivePcm32 = if (activeDevice != null && activeDevice.encodings.isNotEmpty()) {
            devPcm32 || supportsPcm32Direct
        } else {
            supportsPcm32Direct
        }
        val effectivePcm16 = if (activeDevice != null && activeDevice.encodings.isNotEmpty()) {
            devPcm16 || supportsPcm16Direct
        } else {
            supportsPcm16Direct
        }
        val profileMaxRate = directProfilesList.flatMap { it.sampleRates }.maxOrNull()?.takeIf { it > 0 }
        val resolvedMaxRate = maxRate ?: profileMaxRate

        val formats = buildFormatLabels(effectiveFloat, effectivePcm32, effectivePcm24, effectivePcm16)
        val description = buildString {
            if (anyDirect) {
                append("Direct PCM: ")
                append(formats.ifEmpty { listOf("16-bit") }.joinToString("/"))
                if (resolvedMaxRate != null) append(" · ${formatRateKhz(resolvedMaxRate)}")
            } else if (formats.isNotEmpty()) {
                append(formats.joinToString("/"))
                if (resolvedMaxRate != null) append(" · ${formatRateKhz(resolvedMaxRate)}")
            } else {
                append("AudioFlinger mixer (${formatRateKhz(sampleRateHz)})")
            }
        }

        return DirectSupport(
            isDirectSupported = anyDirect,
            isOffloadSupported = anyOffload,
            supportsFloat = effectiveFloat,
            supportsPcm24 = effectivePcm24,
            supportsPcm32 = effectivePcm32,
            supportsPcm16 = effectivePcm16,
            maxSampleRateHz = resolvedMaxRate,
            directProfiles = directProfilesList,
            description = description,
        )
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun checkDirectPlayback(
        audioManager: AudioManager,
        encoding: Int,
        sampleRateHz: Int,
        channelMask: Int,
        attributes: AudioAttributes,
    ): Int {
        val format = AudioFormat.Builder()
            .setEncoding(encoding)
            .setSampleRate(sampleRateHz)
            .setChannelMask(channelMask)
            .build()
        return AudioManager.getDirectPlaybackSupport(format, attributes)
    }

    private fun buildFormatLabels(
        supportsFloat: Boolean,
        supportsPcm32: Boolean,
        supportsPcm24: Boolean,
        supportsPcm16: Boolean,
    ): List<String> = buildList {
        if (supportsFloat) add("Float32")
        if (supportsPcm32) add("32-bit")
        if (supportsPcm24) add("24-bit")
        if (supportsPcm16) add("16-bit")
    }

    private fun formatRateKhz(hz: Int): String =
        if (hz % 1000 == 0) "${hz / 1000} kHz" else "${"%.1f".format(hz / 1000f)} kHz"
}
