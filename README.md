# Remote Executor Service

A simple, asynchronous service designed to execute shell commands on remote executors, simulating a cloud-native CI/CD provisioning environment.

This project was built using **Kotlin**, **Ktor**, and **Docker** (docker-java).

## Prerequisites

To run this project locally, ensure you have the following installed and running:
- **Java 21**
- **Docker Daemon** (Ensure Docker Desktop or the Docker engine is running on your machine, as the service uses it to provision remote executors).

## Launch

Clone the repository and run the application using Gradle:

```shell
./gradlew run
```

The server will start on <http://localhost:8080>.

## Usage

The easiest way to interact with the service is via the built-in Swagger UI. Once the server is running, simply navigate to: <http://localhost:8080/openapi>

Alternatively, you can use curl to test the endpoints:

1. Submit a Job
   ```shell
   curl -X POST http://localhost:8080/jobs \
        -H "Content-Type: application/json" \
        -d '{"cpuCount": 1, "script": "echo \"Hello from Remote Executor!\" && sleep 2"}'
   ```

2. Check Job Status
   ```shell
   curl -X GET http://localhost:8080/jobs/{YOUR_JOB_UUID}
   ```
