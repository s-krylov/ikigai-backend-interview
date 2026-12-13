package org.ikigaidigital.api

import com.fasterxml.jackson.databind.ObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.skyscreamer.jsonassert.JSONAssert
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class TimeDepositApiE2ETest {

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Test
    fun `retrieves all deposits over http`() {
        val response = restTemplate.getForEntity("/api/time-deposits", String::class.java)

        assertDepositsResponse(response)
    }

    @Test
    fun `updates balances with an explicit date over http`() {
        val response = restTemplate.exchange(
            "/api/time-deposits/balances?asOfDate=2024-02-16",
            HttpMethod.PUT,
            HttpEntity.EMPTY,
            String::class.java
        )

        assertDepositsResponse(response)
    }

    @Test
    fun `updates balances without a date over http`() {
        val response = restTemplate.exchange(
            "/api/time-deposits/balances",
            HttpMethod.PUT,
            HttpEntity.EMPTY,
            String::class.java
        )

        assertDepositsResponse(response)
    }

    @Test
    fun `openapi describes both business endpoints and the optional date`() {
        val response = restTemplate.getForEntity("/v3/api-docs", String::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        val paths = objectMapper.readTree(response.body).path("paths")
        assertThat(paths.size()).isEqualTo(2)
        assertThat(paths.path("/api/time-deposits").size()).isEqualTo(1)
        assertThat(paths.path("/api/time-deposits").has("get")).isTrue()
        assertThat(paths.path("/api/time-deposits/balances").size()).isEqualTo(1)
        assertThat(paths.path("/api/time-deposits/balances").has("put")).isTrue()

        val parameters = paths.path("/api/time-deposits/balances").path("put").path("parameters")
        assertThat(parameters.size()).isEqualTo(1)
        val asOfDate = parameters[0]
        assertThat(asOfDate.path("name").asText()).isEqualTo("asOfDate")
        assertThat(asOfDate.path("in").asText()).isEqualTo("query")
        assertThat(asOfDate.path("required").asBoolean()).isFalse()
        assertThat(asOfDate.path("schema").path("type").asText()).isEqualTo("string")
        assertThat(asOfDate.path("schema").path("format").asText()).isEqualTo("date")
    }

    @Test
    fun `swagger ui loads over http`() {
        val response = restTemplate.getForEntity("/swagger-ui.html", String::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).contains("Swagger UI")
    }

    private fun assertDepositsResponse(response: ResponseEntity<String>) {
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.headers.contentType).isEqualTo(MediaType.APPLICATION_JSON)
        JSONAssert.assertEquals(expectedDeposits, response.body, true)
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:16-alpine")

        private val expectedDeposits = """
            [
              {
                "id": 1,
                "planType": "basic",
                "balance": 1000.83,
                "openedDate": "2024-01-01",
                "lastInterestAppliedDate": "2024-02-01",
                "withdrawals": [
                  {
                    "id": 1,
                    "timeDepositId": 1,
                    "amount": 50.00,
                    "date": "2024-02-10"
                  }
                ]
              },
              {
                "id": 2,
                "planType": "premium",
                "balance": 2500.00,
                "openedDate": "2024-01-15",
                "lastInterestAppliedDate": null,
                "withdrawals": []
              }
            ]
        """.trimIndent()
    }
}
