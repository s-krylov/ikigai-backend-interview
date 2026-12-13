package org.ikigaidigital.api

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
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
import java.math.BigDecimal

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class TimeDepositApiE2ETest {

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Test
    fun `updates balances idempotently and preserves withdrawals`() {
        assertMainDeposits(getDeposits(), "1000.83", "2024-02-01", "2500.00", null)
        assertMainDeposits(putBalances("2024-03-16"), "1001.66", "2024-03-16", "2520.88", "2024-03-16")
        assertMainDeposits(putBalances("2024-03-16"), "1001.66", "2024-03-16", "2520.88", "2024-03-16")
        assertMainDeposits(putBalances("2024-03-15"), "1001.66", "2024-03-16", "2520.88", "2024-03-16")
        assertMainDeposits(getDeposits(), "1001.66", "2024-03-16", "2520.88", "2024-03-16")
    }

    @Test
    fun `returns a concise problem for an invalid balance date`() {
        val response = putBalances("not-a-date")

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.headers.contentType).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON)
        val problem = objectMapper.readTree(response.body)
        assertThat(problem.size()).isEqualTo(6)
        assertThat(problem.path("type").asText()).isEqualTo("about:blank")
        assertThat(problem.path("title").asText()).isEqualTo("Bad Request")
        assertThat(problem.path("status").asInt()).isEqualTo(400)
        assertThat(problem.path("detail").asText()).isEqualTo("Invalid asOfDate. Expected YYYY-MM-DD.")
        assertThat(problem.path("instance").asText()).isEqualTo("/api/time-deposits/balances")
        assertThat(problem.path("code").asText()).isEqualTo("INVALID_AS_OF_DATE")
    }

    @Test
    fun `openapi describes both business endpoints and their error contracts`() {
        val response = restTemplate.getForEntity("/v3/api-docs", String::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        val document = objectMapper.readTree(response.body)
        val paths = document.path("paths")
        assertThat(paths.size()).isEqualTo(2)
        assertThat(paths.path("/api/time-deposits").size()).isEqualTo(1)
        assertThat(paths.path("/api/time-deposits").has("get")).isTrue()
        assertThat(paths.path("/api/time-deposits/balances").size()).isEqualTo(1)
        assertThat(paths.path("/api/time-deposits/balances").has("put")).isTrue()

        val asOfDate = paths.path("/api/time-deposits/balances").path("put").path("parameters")[0]
        assertThat(asOfDate.path("name").asText()).isEqualTo("asOfDate")
        assertThat(asOfDate.path("in").asText()).isEqualTo("query")
        assertThat(asOfDate.path("required").asBoolean()).isFalse()
        assertThat(asOfDate.path("schema").path("type").asText()).isEqualTo("string")
        assertThat(asOfDate.path("schema").path("format").asText()).isEqualTo("date")

        val getOperation = paths.path("/api/time-deposits").path("get")
        assertErrorResponses(getOperation, "500")
        assertThat(getOperation.path("responses").has("400")).isFalse()
        assertErrorResponses(paths.path("/api/time-deposits/balances").path("put"), "400", "500")
        assertThat(document.path("components").path("schemas").has("ProblemDetail")).isTrue()
    }

    @Test
    fun `swagger ui loads over http`() {
        val response = restTemplate.getForEntity("/swagger-ui.html", String::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).contains("Swagger UI")
    }

    private fun getDeposits() = restTemplate.getForEntity("/api/time-deposits", String::class.java)

    private fun putBalances(date: String) = restTemplate.exchange(
        "/api/time-deposits/balances?asOfDate=$date",
        HttpMethod.PUT,
        HttpEntity.EMPTY,
        String::class.java
    )

    private fun assertErrorResponses(operation: JsonNode, vararg responseCodes: String) {
        responseCodes.forEach { responseCode ->
            val errorResponse = operation.path("responses").path(responseCode)
            val schema = errorResponse.path("content").path("application/problem+json").path("schema")
            assertThat(schema.path("\$ref").asText()).isEqualTo("#/components/schemas/ProblemDetail")
        }
    }

    private fun assertMainDeposits(
        response: ResponseEntity<String>,
        basicBalance: String,
        basicLastInterestDate: String,
        premiumBalance: String,
        premiumLastInterestDate: String?
    ) {
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        val deposits = objectMapper.readTree(response.body)
        assertThat(deposits).hasSize(11)
        assertDeposit(deposits[0], "basic", basicBalance, "2024-01-01", basicLastInterestDate, "50.00", "2024-01-15")
        assertDeposit(deposits[1], "premium", premiumBalance, "2024-01-15", premiumLastInterestDate)
    }

    private fun assertDeposit(
        deposit: JsonNode,
        planType: String,
        balance: String,
        openedDate: String,
        lastInterestAppliedDate: String?,
        withdrawalAmount: String? = null,
        withdrawalDate: String? = null
    ) {
        assertThat(deposit.path("planType").asText()).isEqualTo(planType)
        assertThat(deposit.path("balance").decimalValue()).isEqualByComparingTo(BigDecimal(balance))
        assertThat(deposit.path("openedDate").asText()).isEqualTo(openedDate)
        if (lastInterestAppliedDate == null) {
            assertThat(deposit.path("lastInterestAppliedDate").isNull).isTrue()
        } else {
            assertThat(deposit.path("lastInterestAppliedDate").asText()).isEqualTo(lastInterestAppliedDate)
        }
        if (withdrawalAmount == null) {
            assertThat(deposit.path("withdrawals")).isEmpty()
        } else {
            val withdrawal = deposit.path("withdrawals").single()
            assertThat(withdrawal.path("amount").doubleValue()).isEqualTo(withdrawalAmount.toDouble())
            assertThat(withdrawal.path("date").asText()).isEqualTo(withdrawalDate)
        }
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:16-alpine")
    }
}
