package dev.jombi.birthminder

import dev.minn.jda.ktx.coroutines.await
import dev.minn.jda.ktx.events.onCommand
import dev.minn.jda.ktx.interactions.components.getOption
import dev.minn.jda.ktx.interactions.commands.option
import dev.minn.jda.ktx.interactions.commands.upsertCommand
import dev.minn.jda.ktx.jdabuilder.createJDA
import io.r2dbc.spi.R2dbcDataIntegrityViolationException
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import net.dv8tion.jda.api.JDA
import net.dv8tion.jda.api.Permission
import net.dv8tion.jda.api.entities.Activity
import net.dv8tion.jda.api.entities.Member
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions
import net.dv8tion.jda.api.requests.GatewayIntent
import net.dv8tion.jda.api.utils.cache.CacheFlag
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.SchemaUtils
import org.jetbrains.exposed.v1.r2dbc.deleteWhere
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction

suspend fun main() {
    val config = BotConfig.fromEnvironment()
    val database = R2dbcDatabase.connect(config.databaseUrl, user = "sa")
    suspendTransaction(db = database) {
        SchemaUtils.create(Birth)
    }

    val jda = createJDA(config.token, intents = GatewayIntent.entries) {
        enableCache(CacheFlag.entries)
        setActivity(Activity.watching("https://jombi.dev"))
    }
    jda.awaitReady()

    jda.upsertCommand("생일등록", "사용자의 생일을 등록합니다") {
        option<Member>("사용자", "타겟 사용자", required = true)
        option<String>("생일", "생일 날짜 (MM/dd 형태)", required = true)
        setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.ADMINISTRATOR))
    }.await()
    jda.upsertCommand("생일삭제", "실수로 생일을 잘못 넣었으면 어쩌죠??") {
        option<Member>("사용자", "타겟 사용자", required = true)
        setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.ADMINISTRATOR))
    }.await()
    jda.upsertCommand("리스트보기", "누구 생일로 추가헀는지 모르겠다고요?").await()

    jda.onCommand("생일등록") { event ->
        val target = event.getOption<Member>("사용자")!!
        val birthday = parseBirthday(event.getOption<String>("생일")!!)
        if (birthday == null) {
            event.reply("생일을 똑바로 입력하세요ㅎㅎ;").setEphemeral(true).await()
            return@onCommand
        }

        val reply = event.deferReply(true).await()
        try {
            suspendTransaction(db = database) {
                Birth.insert {
                    it[birthDate] = birthday
                    it[userId] = target.idLong
                }
            }
            reply.editOriginal("등록됨").await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (generateSequence<Throwable>(e) { it.cause }.any { it is R2dbcDataIntegrityViolationException }) {
                reply.editOriginal("이미 있는거 같은데, /생일삭제 한번 쓰고 등록해보셈요").await()
            } else {
                e.printStackTrace()
                reply.editOriginal("에러난거같음. 김좀비한테 문의 ㄱㄱ").await()
            }
        }
    }

    jda.onCommand("생일삭제") { event ->
        val target = event.getOption<Member>("사용자")!!
        val reply = event.deferReply(true).await()
        suspendTransaction(db = database) {
            Birth.deleteWhere { userId eq target.idLong }
        }
        reply.editOriginal("아마 지워졌을것 ㅎㅎ").await()
    }

    jda.onCommand("리스트보기") { event ->
        val reply = event.deferReply(true).await()
        val users = suspendTransaction(db = database) { Birth.selectAll().toList() }
        val pages = formatBirthdayList(users.map { it[Birth.userId] to it[Birth.birthDate] })
        reply.editOriginal(pages.first()).await()
        for (page in pages.drop(1)) {
            reply.sendMessage(page).setEphemeral(true).await()
        }
    }

    val dailyTask = startTaskEveryDay { today ->
        updateBirthdayRoles(jda, database, config, today)
    }
    Runtime.getRuntime().addShutdownHook(Thread {
        dailyTask.cancel()
        jda.shutdown()
    })
}

private suspend fun updateBirthdayRoles(jda: JDA, database: R2dbcDatabase, config: BotConfig, today: LocalDate) {
    val todayBirthday = today.asBirthday()
    val births = suspendTransaction(db = database) {
        Birth.selectAll().where { Birth.birthDate inList birthdayDatesFor(today) }.toList()
    }
    val guild = requireNotNull(jda.getGuildById(config.guildId)) { "설정한 서버를 찾을 수 없습니다." }
    val king = requireNotNull(guild.getRoleById(config.birthdayRoleId)) { "생일 역할을 찾을 수 없습니다." }

    for (birth in births) {
        val userId = birth[Birth.userId]
        try {
            val member = guild.getMemberById(userId) ?: guild.retrieveMemberById(userId).await()
            if (birth[Birth.birthDate] == todayBirthday) {
                guild.addRoleToMember(member, king).await()
                try {
                    member.user.openPrivateChannel().await()
                        .sendMessage("오늘이 생일인 당신, 여기로 와서 \"킹\" 권한을 즐기도록 하려무나.").await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    println("메시지 보내기 실패: ${member.id}")
                }
            } else {
                guild.removeRoleFromMember(member, king).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            System.err.println("생일 역할 처리 실패: $userId")
            e.printStackTrace()
        }
    }
}

fun startTaskEveryDay(func: suspend (date: LocalDate) -> Unit): Job =
    CoroutineScope(Dispatchers.IO).launch {
        while (isActive) {
            val now = Clock.System.now()
            val midnight = nextSeoulMidnight(now)
            delay(midnight - now)
            try {
                func(midnight.toLocalDateTime(SEOUL).date)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
