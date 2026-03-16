package im.wxh.executor

import im.wxh.executor.job.JobInfo
import im.wxh.executor.job.JobStatus
import io.ktor.server.application.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.util.*
import java.util.concurrent.ConcurrentHashMap

private const val NUM_WORKERS = 5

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

fun Application.worker() {
    repeat(NUM_WORKERS) {
        launch(Dispatchers.IO) {
            startWorker()
        }
    }
}

private suspend fun startWorker() {
    for (jobId in pendingJobs) {
        var jobInfo = jobStore[jobId] ?: continue
        try {
            jobStore[jobId] = jobInfo.copy(status = JobStatus.IN_PROGRESS).also {
                jobInfo = it
            }

            // TODO call executor
        } finally {
            jobStore[jobId] = jobInfo.copy(status = JobStatus.FINISHED)
        }
    }
}
