package com.musx.player.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeAccountTest {
    @Test
    fun acceptsNonEmptySapisidAmongOtherCookies() {
        assertTrue(isValidYouTubeSessionCookie("VISITOR_INFO1_LIVE=visitor; SAPISID=secret-session; SID=other"))
        assertTrue(isValidYouTubeSessionCookie("__Secure-3PAPISID=partitioned-session; HSID=other"))
        assertTrue(isValidYouTubeSessionCookie("__Secure-1PAPISID=partitioned-session"))
    }

    @Test
    fun rejectsMissingOrEmptySapisid() {
        assertFalse(isValidYouTubeSessionCookie("HSID=legacy-session; VISITOR_INFO1_LIVE=visitor"))
        assertFalse(isValidYouTubeSessionCookie("SAPISID=; SID=other"))
        assertFalse(isValidYouTubeSessionCookie(""))
    }

    @Test
    fun doesNotAcceptCookieNameAsSubstring() {
        assertFalse(isValidYouTubeSessionCookie("SAPISID1=not-the-session"))
    }
}
