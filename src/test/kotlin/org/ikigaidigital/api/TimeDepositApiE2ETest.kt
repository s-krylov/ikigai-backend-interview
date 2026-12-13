package org.ikigaidigital.api

import com.fasterxml.jackson.databind.ObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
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
import org.springframework.jdbc.core.JdbcTemplate
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.math.BigDecimal
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class TimeDepositApiE2ETest {

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @BeforeEach
    fun resetBalances() {
        jdbcTemplate.update(DELETE_ADDITIONAL_WITHDRAWALS)
        jdbcTemplate.update(DELETE_ADDITIONAL_DEPOSIT)
        jdbcTemplate.update(RESET_BASIC_DEPOSIT)
        jdbcTemplate.update(RESET_PREMIUM_DEPOSIT)
    }

    @Test
    fun `retrieves seeded deposits over http`() {
        assertDepositsResponse(restTemplate.getForEntity("/api/time-deposits", String::class.java))
    }

    @Test
    fun `preserves the maximum supported balance over http`() {
        jdbcTemplate.update(INSERT_MAXIMUM_BALANCE_DEPOSIT)

        val response = restTemplate.getForEntity("/api/time-deposits", String::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        val deposits = objectMapper.readTree(response.body)
        val maximumBalanceDeposit = deposits.single { it.path("id").asInt() == 3 }
        assertThat(maximumBalanceDeposit.path("balance").decimalValue())
            .isEqualTo(BigDecimal("999999999999.99"))
    }

    @Test
    fun `applies every elapsed month and persists the result`() {
        assertDepositsResponse(
            putBalances("2024-03-16"),
            basicBalance = "1001.66",
            basicLastInterestDate = "2024-03-16",
            premiumBalance = "2520.88",
            premiumLastInterestDate = "2024-03-16"
        )
        assertDepositsResponse(
            restTemplate.getForEntity("/api/time-deposits", String::class.java),
            basicBalance = "1001.66",
            basicLastInterestDate = "2024-03-16",
            premiumBalance = "2520.88",
            premiumLastInterestDate = "2024-03-16"
        )
    }

    @Test
    fun `uses today for monthly calculation when the date is omitted`() {
        val beforeRequest = LocalDate.now()
        jdbcTemplate.update(UPDATE_BASIC_LAST_INTEREST_DATE, beforeRequest.minusMonths(1))
        jdbcTemplate.update(UPDATE_PREMIUM_OPENED_DATE, beforeRequest.minusMonths(2))

        val response = putBalances(null)
        val afterRequest = LocalDate.now()
        val possibleDates = listOf(beforeRequest, afterRequest).distinct()

        assertThat(possibleDates).anySatisfy { date ->
            assertDepositsResponse(
                response,
                basicBalance = "1001.66",
                basicLastInterestDate = date.toString(),
                premiumBalance = "2520.88",
                premiumLastInterestDate = date.toString(),
                premiumOpenedDate = beforeRequest.minusMonths(2).toString()
            )
        }
    }

    @Test
    fun `skips deposits with zero or negative elapsed months`() {
        jdbcTemplate.update(INSERT_FUTURE_DEPOSIT)

        val response = putBalances("2024-02-16")

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        val deposits = objectMapper.readTree(response.body)
        assertThat(deposits).hasSize(3)
        assertThat(deposits[0].path("balance").decimalValue()).isEqualTo(BigDecimal("1000.83"))
        assertThat(deposits[0].path("lastInterestAppliedDate").asText()).isEqualTo("2024-02-01")
        assertThat(deposits[1].path("balance").decimalValue()).isEqualByComparingTo("2500.00")
        assertThat(deposits[1].path("lastInterestAppliedDate").isNull).isTrue()
        assertThat(deposits[2].path("balance").decimalValue()).isEqualByComparingTo("100.00")
        assertThat(deposits[2].path("lastInterestAppliedDate").isNull).isTrue()
    }

    @Test
    fun `applies two months with compounding for a student deposit`() {
        jdbcTemplate.update(INSERT_STUDENT_DEPOSIT)

        val response = putBalances("2024-03-16")

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        val deposits = objectMapper.readTree(response.body)
        val student = deposits.single { it.path("id").asInt() == 3 }
        assertThat(student.path("balance").decimalValue()).isEqualTo(BigDecimal("1005.01"))
        assertThat(student.path("lastInterestAppliedDate").asText()).isEqualTo("2024-03-16")
    }

    @ParameterizedTest
    @CsvSource("2024-03-16, 2024-03-16", "2024-03-16, 2024-03-15")
    fun `repeated and stale dates do not repeat monthly applications`(
        initialDate: String,
        requestDate: String
    ) {
        assertDepositsResponse(
            putBalances(initialDate),
            basicBalance = "1001.66",
            basicLastInterestDate = "2024-03-16",
            premiumBalance = "2520.88",
            premiumLastInterestDate = "2024-03-16"
        )
        assertDepositsResponse(
            putBalances(requestDate),
            basicBalance = "1001.66",
            basicLastInterestDate = "2024-03-16",
            premiumBalance = "2520.88",
            premiumLastInterestDate = "2024-03-16"
        )
    }

    @Test
    fun `concurrent retries apply each month only once`() {
        val executor = Executors.newFixedThreadPool(2)
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)
        try {
            val responses = (1..2).map {
                executor.submit<ResponseEntity<String>> {
                    ready.countDown()
                    start.await(5, TimeUnit.SECONDS)
                    putBalances("2024-03-16")
                }
            }
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue()
            start.countDown()

            responses.map { it.get(15, TimeUnit.SECONDS) }.forEach { response ->
                assertDepositsResponse(
                    response,
                    basicBalance = "1001.66",
                    basicLastInterestDate = "2024-03-16",
                    premiumBalance = "2520.88",
                    premiumLastInterestDate = "2024-03-16"
                )
            }
            assertDepositsResponse(
                restTemplate.getForEntity("/api/time-deposits", String::class.java),
                basicBalance = "1001.66",
                basicLastInterestDate = "2024-03-16",
                premiumBalance = "2520.88",
                premiumLastInterestDate = "2024-03-16"
            )
        } finally {
            start.countDown()
            executor.shutdownNow()
        }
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

    private fun putBalances(date: String?): ResponseEntity<String> {
        val path = date?.let { "/api/time-deposits/balances?asOfDate=$it" } ?: "/api/time-deposits/balances"
        return restTemplate.exchange(path, HttpMethod.PUT, HttpEntity.EMPTY, String::class.java)
    }

    private fun assertDepositsResponse(
        response: ResponseEntity<String>,
        basicBalance: String = "1000.83",
        basicLastInterestDate: String = "2024-02-01",
        premiumBalance: String = "2500.00",
        premiumLastInterestDate: String? = null,
        premiumOpenedDate: String = "2024-01-15"
    ) {
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.headers.contentType).isEqualTo(MediaType.APPLICATION_JSON)
        JSONAssert.assertEquals(
            expectedDeposits(
                basicBalance,
                basicLastInterestDate,
                premiumBalance,
                premiumLastInterestDate,
                premiumOpenedDate
            ),
            response.body,
            true
        )
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:16-alpine")

        private const val DELETE_ADDITIONAL_WITHDRAWALS = "DELETE FROM withdrawals WHERE \"timeDepositId\" >= 3"
        private const val DELETE_ADDITIONAL_DEPOSIT = "DELETE FROM \"timeDeposits\" WHERE id >= 3"
        private const val RESET_BASIC_DEPOSIT = """
            UPDATE "timeDeposits"
            SET balance = 1000.83, "openedDate" = DATE '2024-01-01',
                "lastInterestAppliedDate" = DATE '2024-02-01'
            WHERE id = 1
        """
        private const val RESET_PREMIUM_DEPOSIT = """
            UPDATE "timeDeposits"
            SET balance = 2500.00, "openedDate" = DATE '2024-01-15',
                "lastInterestAppliedDate" = NULL
            WHERE id = 2
        """
        private const val INSERT_MAXIMUM_BALANCE_DEPOSIT = """
            INSERT INTO "timeDeposits" (id, "planType", balance, "openedDate", "lastInterestAppliedDate")
            VALUES (3, 'basic', 999999999999.99, DATE '2024-01-01', NULL)
        """
        private const val UPDATE_BASIC_LAST_INTEREST_DATE =
            "UPDATE \"timeDeposits\" SET \"lastInterestAppliedDate\" = ? WHERE id = 1"
        private const val UPDATE_PREMIUM_OPENED_DATE =
            "UPDATE \"timeDeposits\" SET \"openedDate\" = ?, \"lastInterestAppliedDate\" = NULL WHERE id = 2"
        private const val INSERT_FUTURE_DEPOSIT = """
            INSERT INTO "timeDeposits" (id, "planType", balance, "openedDate", "lastInterestAppliedDate")
            VALUES (3, 'basic', 100.00, DATE '2025-01-01', NULL)
        """
        private const val INSERT_STUDENT_DEPOSIT = """
            INSERT INTO "timeDeposits" (id, "planType", balance, "openedDate", "lastInterestAppliedDate")
            VALUES (3, 'student', 1000.00, DATE '2024-01-01', NULL)
        """

        private fun expectedDeposits(
            basicBalance: String,
            basicLastInterestDate: String,
            premiumBalance: String,
            premiumLastInterestDate: String?,
            premiumOpenedDate: String
        ) = """
            [
              {
                "id": 1,
                "planType": "basic",
                "balance": $basicBalance,
                "openedDate": "2024-01-01",
                "lastInterestAppliedDate": "$basicLastInterestDate",
                "withdrawals": [
                  {
                    "id": 1,
                    "timeDepositId": 1,
                    "amount": 50.00,
                    "date": "2024-01-15"
                  }
                ]
              },
              {
                "id": 2,
                "planType": "premium",
                "balance": $premiumBalance,
                "openedDate": "$premiumOpenedDate",
                "lastInterestAppliedDate": ${premiumLastInterestDate?.let { "\"$it\"" } ?: "null"},
                "withdrawals": []
              }
            ]
        """.trimIndent()
    }
}
