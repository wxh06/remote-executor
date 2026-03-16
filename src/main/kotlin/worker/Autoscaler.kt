package im.wxh.executor.worker

import im.wxh.executor.job.ResourceSpec
import io.ktor.util.logging.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import java.util.concurrent.ConcurrentHashMap

class Autoscaler(capacity: Int, private val defaultResources: ResourceSpec) {
    private val log = KtorSimpleLogger("Autoscaler")

    private val warmPool = Channel<RemoteExecutor>(capacity)
    private val semaphore = Semaphore(capacity)
    private val trackedExecutors = ConcurrentHashMap.newKeySet<RemoteExecutor>()

    suspend fun startDaemon() = coroutineScope {
        while (isActive) {
            semaphore.acquire()

            val executor = DockerJavaExecutor()
            trackedExecutors.add(executor)

            try {
                executor.initialize(defaultResources)
                warmPool.send(executor)
            } catch (e: Exception) {
                // Initialization failed
                destroyExecutor(executor)
                semaphore.release()
                delay(3000)
            }
        }
    }

    suspend fun acquireWarmExecutor(): RemoteExecutor {
        val executor = warmPool.receive()
        semaphore.release()
        return executor
    }

    suspend fun destroyExecutor(executor: RemoteExecutor) {
        trackedExecutors.remove(executor)
        executor.shutdown()
    }

    fun shutdownAll() {
        log.info("Initiating emergency shutdown. Cleaning up ${trackedExecutors.size} containers...")
        warmPool.close()

        trackedExecutors.forEach { executor ->
            try {
                runBlocking { executor.shutdown() }
            } catch (e: Exception) {
                log.error("Failed to clean up an executor: ${e.message}")
            }
        }
        trackedExecutors.clear()
        log.info("Cleanup complete.")
    }
}
