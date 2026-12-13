package org.ikigaidigital.api

import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.nullValue
import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.persistence.Withdrawal
import org.ikigaidigital.service.TimeDepositDetails
import org.ikigaidigital.service.TimeDepositService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal
import java.time.LocalDate

@WebMvcTest(TimeDepositController::class)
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
        val asOfDate = LocalDate.parse("2024-02-16")
        `when`(timeDepositService.updateBalances(asOfDate)).thenReturn(deposits)

        mockMvc.perform(
            put("/api/time-deposits/balances")
                .param("asOfDate", asOfDate.toString())
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].balance").value(1000.83))
            .andExpect(jsonPath("$[1].balance").value(2500.00))

        verify(timeDepositService).updateBalances(asOfDate)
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

    companion object {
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
