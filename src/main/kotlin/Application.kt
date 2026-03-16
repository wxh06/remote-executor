package im.wxh.executor

import im.wxh.executor.job.JobInfo
import im.wxh.executor.job.JobStatus
import im.wxh.executor.worker.DockerJavaExecutor
import im.wxh.executor.worker.ExecutionResult
import im.wxh.executor.worker.RemoteExecutor
import io.ktor.server.application.*
import io.ktor.util.logging.*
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
        val log = KtorSimpleLogger("Job $jobId")
        var jobInfo = jobStore[jobId] ?: continue
        val executor: RemoteExecutor = DockerJavaExecutor()
        var result: ExecutionResult? = null
        try {
            executor.initialize(jobInfo.resources)
            log.info("Initialized")

            jobStore[jobId] = jobInfo.copy(status = JobStatus.IN_PROGRESS).also {
                jobInfo = it
            }

            result = executor.execute(jobInfo.script)
            log.info("Completed")
        } finally {
            jobStore[jobId] = jobInfo.copy(status = JobStatus.FINISHED, result = result)
            executor.shutdown()
        }
    }
}
