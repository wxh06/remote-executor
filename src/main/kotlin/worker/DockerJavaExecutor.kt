package im.wxh.executor.worker

import com.github.dockerjava.api.DockerClient
import com.github.dockerjava.api.async.ResultCallback
import com.github.dockerjava.api.model.Frame
import com.github.dockerjava.api.model.HostConfig
import com.github.dockerjava.core.DefaultDockerClientConfig
import com.github.dockerjava.core.DockerClientImpl
import com.github.dockerjava.httpclient5.ApacheDockerHttpClient
import im.wxh.executor.job.ResourceSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val IMAGE = "alpine"

class DockerJavaExecutor : RemoteExecutor {
    private val dockerClient: DockerClient

    init {
        val config: DefaultDockerClientConfig = DefaultDockerClientConfig.createDefaultConfigBuilder().build()
        val httpClient: ApacheDockerHttpClient = ApacheDockerHttpClient.Builder().dockerHost(config.dockerHost).build()
        dockerClient =
            DockerClientImpl.getInstance(DefaultDockerClientConfig.createDefaultConfigBuilder().build(), httpClient)
    }

    private var containerId: String? = null
    override val initialized: Boolean get() = containerId != null

    override suspend fun initialize(resources: ResourceSpec) {
        withContext(Dispatchers.IO) {
            val hostConfig = HostConfig.newHostConfig()
            if (resources.memory != null) hostConfig.withMemory(resources.memory)
            if (resources.cpuCount != null) hostConfig.withNanoCPUs(resources.cpuCount * 1_000_000_000L) // 1 CPU = 1,000,000,000 NanoCPUs

            val container =
                dockerClient.createContainerCmd(IMAGE).withCmd("tail", "-f", "/dev/null").withHostConfig(hostConfig)
                    .exec()
            containerId = container.id
            dockerClient.startContainerCmd(container.id).exec()
        }
    }

    override suspend fun execute(script: String): ExecutionResult {
        val currentContainerId = containerId ?: throw IllegalStateException("Container not initialized.")

        return withContext(Dispatchers.IO) {
            val exec = dockerClient.execCreateCmd(currentContainerId).withAttachStdout(true).withAttachStderr(true)
                .withCmd("sh", "-c", script).exec()

            val callback = OutputCallback()
            dockerClient.execStartCmd(exec.id).exec(callback).awaitCompletion()
            val inspectExecResponse = dockerClient.inspectExecCmd(exec.id).exec()
            val exitCode = inspectExecResponse.exitCodeLong.toInt()
            ExecutionResult(exitCode, callback.output)
        }
    }

    override suspend fun shutdown() {
        val currentContainerId = containerId ?: return

        withContext(Dispatchers.IO) {
            dockerClient.use {
                it.removeContainerCmd(currentContainerId).withForce(true).exec()
            }
        }
    }
}

/** Collects streamed Docker exec frames and exposes them as a UTF-8 string. */
private class OutputCallback : ResultCallback.Adapter<Frame>() {
    private val outputStream = ByteArrayOutputStream()
    val output: String get() = outputStream.toString(Charsets.UTF_8.name())
    override fun onNext(frame: Frame?) {
        if (frame != null) outputStream.write(frame.payload)
        super.onNext(frame)
    }
}
