package im.wxh.executor.job

import kotlinx.serialization.Serializable

@Serializable
data class ResourceSpec(val memory: Long?, val cpuCount: Int?)
