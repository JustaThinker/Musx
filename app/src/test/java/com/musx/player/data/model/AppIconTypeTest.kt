package com.musx.player.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconTypeTest {

    @Test
    fun `all app icon options have unique ids, resources, and manifest aliases`() {
        val entries = AppIconType.entries
        assertEquals(7, entries.size)
        assertEquals(entries.size, entries.map { it.value }.distinct().size)
        assertEquals(entries.size, entries.map { it.iconRes }.distinct().size)
        assertEquals(entries.size, entries.map { it.aliasClassName }.distinct().size)
        entries.forEach { option ->
            assertTrue(option.title.isNotBlank())
            assertTrue(option.description.isNotBlank())
            assertTrue(option.aliasClassName.startsWith("com.musx.player.MainActivity"))
        }
    }
}
