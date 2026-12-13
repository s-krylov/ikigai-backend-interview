package org.ikigaidigital.api

import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.nullValue
import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.persistence.Withdrawal
import org.ikigaidigital.service.TimeDepositDetails
import org.ikigaidigital.service.TimeDepositService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.dao.DataAccessResourceFailureException
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal
import java.time.LocalDate

@WebMvcTest(TimeDepositController::class)
@ExtendWith(OutputCaptureExtension::class)
class TimeDepositControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var timeDepositService: TimeDepositService

    @BeforeEach
    fun setUp() {
        `when`(timeDepositService.getTimeDeposits()).thenReturn(deposits)
    }

    @Test
    fun `retrieves deposits with withdrawals`() {
        mockMvc.perform(get("/api/time-deposits"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].planType").value("basic"))
            .andExpect(jsonPath("$[0].balance").value(1000.83))
            .andExpect(jsonPath("$[0].openedDate").value("2024-01-01"))
            .andExpect(jsonPath("$[0].lastInterestAppliedDate").value("2024-02-01"))
            .andExpect(jsonPath("$[0].withdrawals.length()").value(1))
            .andExpect(jsonPath("$[0].withdrawals[0].id").value(1))
            .andExpect(jsonPath("$[0].withdrawals[0].timeDepositId").value(1))
            .andExpect(jsonPath("$[0].withdrawals[0].amount").value(50.00))
            .andExpect(jsonPath("$[0].withdrawals[0].date").value("2024-01-15"))
            .andExpect(jsonPath("$[1].id").value(2))
            .andExpect(jsonPath("$[1].lastInterestAppliedDate").value(nullValue()))
            .andExpect(jsonPath("$[1].withdrawals").isEmpty)
    }

    @Test
    fun `passes an explicit balance date to the service`() {
        `when`(timeDepositService.updateBalances(BALANCE_DATE)).thenReturn(deposits)

        mockMvc.perform(
            put("/api/time-deposits/balances")
                .param("asOfDate", BALANCE_DATE.toString())
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].balance").value(1000.83))
            .andExpect(jsonPath("$[1].balance").value(2500.00))

        verify(timeDepositService).updateBalances(BALANCE_DATE)
    }

    @Test
    fun `passes today to the service when the balance date is omitted`() {
        val beforeRequest = LocalDate.now()
        `when`(timeDepositService.updateBalances(beforeRequest)).thenReturn(deposits)
        `when`(timeDepositService.updateBalances(beforeRequest.plusDays(1))).thenReturn(deposits)

        mockMvc.perform(put("/api/time-deposits/balances"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))

        val afterRequest = LocalDate.now()
        val actualDate = mockingDetails(timeDepositService).invocations
            .single { it.method.name == "updateBalances" }
            .arguments[0] as LocalDate
        assertThat(actualDate)
            .isAfterOrEqualTo(beforeRequest)
            .isBeforeOrEqualTo(afterRequest)
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-date", "2024-02-30", "2024/02/16", "2024-13-01"])
    fun `rejects invalid balance dates with a concise logged problem`(invalidDate: String, output: CapturedOutput) {
        mockMvc.perform(put("/api/time-deposits/balances").param("asOfDate", invalidDate))
            .andExpect(status().isBadRequest)
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.type").value("about:blank"))
            .andExpect(jsonPath("$.title").value("Bad Request"))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.detail").value("Invalid asOfDate. Expected YYYY-MM-DD."))
            .andExpect(jsonPath("$.instance").value("/api/time-deposits/balances"))
            .andExpect(jsonPath("$.code").value("INVALID_AS_OF_DATE"))
            .andExpect(jsonPath("$.length()").value(6))

        assertThat(output).contains("Request rejected with INVALID_AS_OF_DATE")
    }

    @ParameterizedTest
    @CsvSource(
        "GET, /api/time-deposits",
        "PUT, /api/time-deposits/balances?asOfDate=2024-02-16"
    )
    fun `returns an internal error without details for database failures and logs the cause`(
        method: String,
        path: String,
        output: CapturedOutput
    ) {
        val exception = DataAccessResourceFailureException("connection refused")
        `when`(timeDepositService.getTimeDeposits()).thenThrow(exception)
        `when`(timeDepositService.updateBalances(BALANCE_DATE)).thenThrow(exception)

        mockMvc.perform(request(HttpMethod.valueOf(method), path))
            .andExpect(status().isInternalServerError)
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Internal server error"))
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(jsonPath("$.detail").doesNotExist())
            .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
            .andExpect(jsonPath("$.length()").value(5))

        assertThat(output)
            .contains("Database operation failed while processing")
            .contains(exception.message)
    }

    @Test
    fun `hides unexpected failures from the response and logs them`(output: CapturedOutput) {
        `when`(timeDepositService.getTimeDeposits()).thenThrow(IllegalStateException("sensitive implementation detail"))

        mockMvc.perform(get("/api/time-deposits"))
            .andExpect(status().isInternalServerError)
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Internal server error"))
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(jsonPath("$.detail").value("Unexpected server error."))
            .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
            .andExpect(jsonPath("$.length()").value(6))

        assertThat(output)
            .contains("Unexpected error while processing /api/time-deposits")
            .contains("sensitive implementation detail")
    }

    @Test
    fun `uses problem details for spring mvc errors`() {
        mockMvc.perform(post("/api/time-deposits"))
            .andExpect(status().isMethodNotAllowed)
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(header().string("Allow", containsString("GET")))
            .andExpect(jsonPath("$.status").value(405))
            .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
            .andExpect(jsonPath("$.length()").value(6))
    }

    companion object {
        private val BALANCE_DATE = LocalDate.parse("2024-02-16")
        private val deposits = listOf(
            TimeDepositDetails(
                TimeDeposit(1, "basic", 1000.83, LocalDate.parse("2024-01-01"), LocalDate.parse("2024-02-01")),
                listOf(Withdrawal(1, 1, BigDecimal("50.00"), LocalDate.parse("2024-01-15")))
            ),
            TimeDepositDetails(
                TimeDeposit(2, "premium", 2500.00, LocalDate.parse("2024-01-15")),
                emptyList()
            )
        )

    }
}
