package im.wxh.executor.job

import im.wxh.executor.UUIDSerializer
import im.wxh.executor.worker.ExecutionResult
import kotlinx.serialization.Serializable
import java.util.*

@Serializable
data class JobInfo(
    @Serializable(with = UUIDSerializer::class) val id: UUID,
    val resources: ResourceSpec,
    val script: String,
    // Using 'val' ensures immutability. In a concurrent environment,
    // it is strictly safer to update state using .copy() and replacing
    // the whole object in the ConcurrentHashMap to prevent race conditions.
    val status: JobStatus = JobStatus.QUEUED,
    val result: ExecutionResult? = null,
)
