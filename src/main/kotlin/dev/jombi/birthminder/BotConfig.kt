package dev.jombi.birthminder

class BotConfig(
    val token: String,
    val guildId: Long,
    val birthdayRoleId: Long,
    val databaseUrl: String,
) {
    companion object {
        fun fromEnvironment(env: Map<String, String> = System.getenv()): BotConfig {
            val token = requireNotNull(env["DISCORD_TOKEN"]?.takeIf { it.isNotBlank() }) {
                "DISCORD_TOKEN 환경변수에 봇 토큰을 설정하세요."
            }
            return BotConfig(
                token = token,
                guildId = (env["DISCORD_GUILD_ID"] ?: "1388911044814176306").toLong(),
                birthdayRoleId = (env["DISCORD_BIRTHDAY_ROLE_ID"] ?: "1447709157712072724").toLong(),
                databaseUrl = env["BIRTHMINDER_DATABASE_URL"] ?: "r2dbc:h2:file:///./db",
            )
        }
    }
}
