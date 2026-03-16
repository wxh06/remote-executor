package im.wxh.executor.worker

import kotlinx.serialization.Serializable

@Serializable
data class ExecutionResult(val exitCode: Int, val output: String)
