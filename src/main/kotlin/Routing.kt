package im.wxh.executor

import im.wxh.executor.job.JobInfo
import im.wxh.executor.job.ResourceSpec
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import java.util.*

@Serializable
data class JobRequest(val memory: Long? = null, val cpuCount: Int? = null, val script: String)

@Serializable
data class JobCreationResponse(@Serializable(with = UUIDSerializer::class) val id: UUID)

fun Application.configureRouting() {
    routing {
        post("/jobs") {
            val job = call.receive<JobRequest>()
            val jobId = UUID.randomUUID()
            val jobInfo = JobInfo(jobId, ResourceSpec(job.memory, job.cpuCount), job.script)
            jobStore[jobId] = jobInfo

            pendingJobs.send(jobId)

            call.respond(HttpStatusCode.Accepted, JobCreationResponse(jobId))
        }

        get("/jobs") {
            call.respond(jobStore.keys.map { it.toString() })
        }

        get("/jobs/{id}") {
            val jobId = try {
                UUID.fromString(call.parameters["id"])
            } catch (_: IllegalArgumentException) {
                return@get call.respond(HttpStatusCode.BadRequest)
            }
            val jobInfo = jobStore[jobId] ?: return@get call.respond(HttpStatusCode.NotFound)
            call.respond(jobInfo)
        }
    }
}
