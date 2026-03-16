package im.wxh.executor.worker

import com.github.dockerjava.api.DockerClient
import com.github.dockerjava.core.DefaultDockerClientConfig
import com.github.dockerjava.core.DockerClientImpl
import com.github.dockerjava.core.command.ExecStartResultCallback
import com.github.dockerjava.httpclient5.ApacheDockerHttpClient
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

    override suspend fun initialize() {
        withContext(Dispatchers.IO) {
            val container = dockerClient.createContainerCmd(IMAGE).withCmd("tail", "-f", "/dev/null").exec()
            containerId = container.id
            dockerClient.startContainerCmd(container.id).exec()
        }
    }

    override suspend fun execute(script: String): ExecutionResult {
        val currentContainerId = containerId ?: throw IllegalStateException("Container not initialized.")

        return withContext(Dispatchers.IO) {
            val exec = dockerClient.execCreateCmd(currentContainerId).withAttachStdout(true).withAttachStderr(true)
                .withCmd("sh", "-c", script).exec()

            val outputStream = ByteArrayOutputStream()
            dockerClient.execStartCmd(exec.id).exec(ExecStartResultCallback(outputStream, outputStream))
                .awaitCompletion()
            val output = outputStream.toString(Charsets.UTF_8.name())
            val inspectExecResponse = dockerClient.inspectExecCmd(exec.id).exec()
            val exitCode = inspectExecResponse.exitCodeLong.toInt()
            ExecutionResult(exitCode, output)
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
