package im.wxh.executor

import im.wxh.executor.job.JobInfo
import io.ktor.server.application.*
import kotlinx.coroutines.channels.Channel
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

internal val jobStore = ConcurrentHashMap<UUID, JobInfo>()
internal val pendingJobs = Channel<UUID>(Channel.UNLIMITED)

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    configureSerialization()
    configureMonitoring()
    configureRouting()
}
