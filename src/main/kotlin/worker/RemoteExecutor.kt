package im.wxh.executor.worker

interface RemoteExecutor {
    suspend fun initialize()
    suspend fun execute(script: String): ExecutionResult
    suspend fun shutdown()
}
