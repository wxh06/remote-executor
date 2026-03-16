package im.wxh.executor.job

import im.wxh.executor.worker.ExecutionResult
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface JobState {
    @Serializable
    @SerialName("QUEUED")
    data object Queued : JobState

    @Serializable
    @SerialName("IN_PROGRESS")
    data object InProgress : JobState

    @Serializable
    @SerialName("FINISHED")
    data class Finished(val result: ExecutionResult) : JobState

    @Serializable
    @SerialName("FAILED")
    data class Failed(val message: String?) : JobState
}
