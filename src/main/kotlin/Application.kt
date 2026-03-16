package im.wxh.executor

import im.wxh.executor.job.JobInfo
import im.wxh.executor.job.JobState
import im.wxh.executor.job.ResourceSpec
import im.wxh.executor.worker.Autoscaler
import im.wxh.executor.worker.DockerJavaExecutor
import im.wxh.executor.worker.RemoteExecutor
import io.ktor.server.application.*
import io.ktor.util.logging.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.util.*
import java.util.concurrent.ConcurrentHashMap

private const val NUM_WORKERS = 5
private val DEFAULT_RESOURCES = ResourceSpec(cpuCount = 1, memory = null)

private val autoscaler = Autoscaler(capacity = 3, defaultResources = DEFAULT_RESOURCES)

internal val jobStore = ConcurrentHashMap<UUID, JobInfo>()
internal val pendingJobs = Channel<UUID>(Channel.UNLIMITED)

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    configureSerialization()
    configureMonitoring()
    configureRouting()
    configureHTTP()
}

fun Application.worker() {
    launch(Dispatchers.IO) {
        autoscaler.startDaemon()
    }

    repeat(NUM_WORKERS) {
        launch(Dispatchers.IO) {
            startWorker()
        }
    }

    monitor.subscribe(ApplicationStopping) {
        log.info("Received shutdown signal. Starting graceful cleanup...")
        autoscaler.shutdownAll()
    }
}

private suspend fun startWorker() {
    for (jobId in pendingJobs) {
        val log = KtorSimpleLogger("Job $jobId")
        var jobInfo = jobStore[jobId] ?: continue
        val isStandardJob = jobInfo.resources == DEFAULT_RESOURCES
        val executor: RemoteExecutor = if (isStandardJob) autoscaler.acquireWarmExecutor().also {
            log.info("Fetched WARM machine")
        }
        else DockerJavaExecutor()
        try {
            if (!executor.initialized) {
                executor.initialize(jobInfo.resources)
                log.info("Initialized CODE machine")
            }

            jobStore[jobId] = jobInfo.copy(state = JobState.InProgress).also {
                jobInfo = it
            }

            val result = executor.execute(jobInfo.script)
            jobStore[jobId] = jobInfo.copy(state = JobState.Finished(result))
            log.info("Completed")
        } catch (e: Exception) {
            jobStore[jobId] = jobInfo.copy(state = JobState.Failed(e.message))
            log.info("Failed")
        } finally {
            autoscaler.destroyExecutor(executor)
        }
    }
}
