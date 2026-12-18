package com.musx.player.playback

import com.musx.player.data.model.OutputPcmMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioOutputPolicyTest {

    @Test
    fun floatOutputEnabledOnlyForSupportedUsbOrHiResRoute() {
        assertTrue(
            AudioOutputPolicy.shouldUseFloatOutput(
                requestedMode = OutputPcmMode.FLOAT_32,
                isPreferredUsbRoute = true,
                advertisesPcmFloat = true,
            )
        )
        assertFalse(
            AudioOutputPolicy.shouldUseFloatOutput(
                requestedMode = OutputPcmMode.PCM_16,
                isPreferredUsbRoute = true,
                advertisesPcmFloat = true,
            )
        )
        assertFalse(
            AudioOutputPolicy.shouldUseFloatOutput(
                requestedMode = OutputPcmMode.FLOAT_32,
                routeKind = AudioRouting.Kind.PHONE,
                advertisesPcmFloat = true,
            )
        )
        assertTrue(
            AudioOutputPolicy.shouldUseFloatOutput(
                requestedMode = OutputPcmMode.PCM_16,
                routeKind = AudioRouting.Kind.BLUETOOTH,
                advertisesPcmFloat = false,
                bluetoothCodecBitDepth = 24,
            )
        )
    }

    @Test
    fun flagsKnownUnsafeExynosFloatFlacDecoders() {
        assertTrue(AudioOutputPolicy.isUnsafeFloatFlacDecoder("c2.sec.flac.decoder"))
        assertTrue(AudioOutputPolicy.isUnsafeFloatFlacDecoder("OMX.SEC.flac.decoder"))
        assertFalse(AudioOutputPolicy.isUnsafeFloatFlacDecoder("c2.android.flac.decoder"))
    }

    @Test
    fun audioRoutingClassifiesDeviceFormFromName() {
        assertEquals(AudioRouting.Form.BUDS, AudioRouting.formFromName("AirPods Pro"))
        assertEquals(AudioRouting.Form.HEADPHONES, AudioRouting.formFromName("Sony WH-1000XM5"))
        assertEquals(AudioRouting.Form.SPEAKER, AudioRouting.formFromName("JBL Flip 6"))
    }
}
