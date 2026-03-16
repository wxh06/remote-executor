package im.wxh.executor

import im.wxh.executor.job.JobInfo
import im.wxh.executor.job.ResourceSpec
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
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
        }.describe {
            summary = "Submit a new execution job"
            description = """
                Submit a shell script along with the required resources (e.g., CPU, memory). 
                The system will automatically provision a remote executor (using cold start or pre-warmed pool) 
                and execute the script asynchronously. Returns a Job ID for status tracking.
            """.trimIndent()
        }

        get("/jobs") {
            call.respond(jobStore.keys.map { it.toString() })
        }.describe {
            summary = "List all jobs"
            description =
                "Retrieves a list of UUIDs for all jobs currently tracked by the system (including QUEUED, IN_PROGRESS, and FINISHED states)."
        }

        get("/jobs/{id}") {
            val jobId = try {
                UUID.fromString(call.parameters["id"])
            } catch (_: IllegalArgumentException) {
                return@get call.respond(HttpStatusCode.BadRequest)
            }
            val jobInfo = jobStore[jobId] ?: return@get call.respond(HttpStatusCode.NotFound)
            call.respond(jobInfo)
        }.describe {
            summary = "Get job details and status"
            description = """
                Retrieve the current state, requested resource specifications, and the original script of a specific job by its ID. 
                If the job has reached the FINISHED state, the response will also include the execution result (exit code and standard output/error).
            """.trimIndent()
        }
    }
}
