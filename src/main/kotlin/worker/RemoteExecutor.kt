package im.wxh.executor.worker

import im.wxh.executor.job.ResourceSpec

interface RemoteExecutor {
    val initialized: Boolean
    suspend fun initialize(resources: ResourceSpec)
    suspend fun execute(script: String): ExecutionResult
    suspend fun shutdown()
}
