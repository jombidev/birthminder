package dev.jombi.birthminder

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BotConfigTest {
    @Test
    fun `token must be supplied explicitly`() {
        assertFailsWith<IllegalArgumentException> { BotConfig.fromEnvironment(emptyMap()) }
        assertFailsWith<IllegalArgumentException> { BotConfig.fromEnvironment(mapOf("DISCORD_TOKEN" to " ")) }
    }

    @Test
    fun `original deployment defaults are preserved`() {
        val config = BotConfig.fromEnvironment(mapOf("DISCORD_TOKEN" to "test-only"))
        assertEquals(1388911044814176306L, config.guildId)
        assertEquals(1447709157712072724L, config.birthdayRoleId)
        assertEquals("r2dbc:h2:file:///./db", config.databaseUrl)
    }

    @Test
    fun `deployment settings can be overridden`() {
        val config = BotConfig.fromEnvironment(mapOf(
            "DISCORD_TOKEN" to "test-only",
            "DISCORD_GUILD_ID" to "123",
            "DISCORD_BIRTHDAY_ROLE_ID" to "456",
            "BIRTHMINDER_DATABASE_URL" to "r2dbc:h2:mem:///test",
        ))
        assertEquals(123L, config.guildId)
        assertEquals(456L, config.birthdayRoleId)
        assertEquals("r2dbc:h2:mem:///test", config.databaseUrl)
    }
}
