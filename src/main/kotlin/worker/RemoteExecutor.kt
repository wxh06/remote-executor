package im.wxh.executor.worker

import im.wxh.executor.job.ResourceSpec

interface RemoteExecutor {
    suspend fun initialize(resources: ResourceSpec)
    suspend fun execute(script: String): ExecutionResult
    suspend fun shutdown()
}
