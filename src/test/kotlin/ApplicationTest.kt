package im.wxh.executor

import im.wxh.executor.job.JobInfo
import im.wxh.executor.job.ResourceSpec
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import java.util.*
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ApplicationTest {

    @Test
    fun testJobCreation() = testApplication {
        application {
            module()
        }

        val client = createClient {
            install(ContentNegotiation) { json() }
        }

        val req = JobRequest(cpuCount = 1, script = "sleep 1")
        val jobId = client.post("/jobs") {
            contentType(ContentType.Application.Json)
            setBody(req)
        }.apply {
            assertEquals(HttpStatusCode.Accepted, status)
        }.body<JobCreationResponse>().id
        val expectedJobInfo = JobInfo(jobId, ResourceSpec(req.memory, req.cpuCount), req.script)

        client.get("/jobs").apply {
            assertEquals(HttpStatusCode.OK, status)
            assertContains(body<List<String>>(), jobId.toString())
        }
        client.get("/jobs/${jobId}").apply {
            assertEquals(HttpStatusCode.OK, status)
            assertEquals(expectedJobInfo, body())
        }
    }

    @Test
    fun testJobRetrievalFailure() = testApplication {
        application {
            module()
        }

        client.get("/jobs/0").apply {
            assertEquals(HttpStatusCode.BadRequest, status)
        }
        client.get("/jobs/${UUID.randomUUID()}").apply {
            assertEquals(HttpStatusCode.NotFound, status)
        }
    }

}
