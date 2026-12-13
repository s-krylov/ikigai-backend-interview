package org.ikigaidigital.api

import org.hamcrest.Matchers.nullValue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(TimeDepositController::class)
class TimeDepositControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun `retrieves hardcoded deposits with withdrawals`() {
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
            .andExpect(jsonPath("$[0].withdrawals[0].date").value("2024-02-10"))
            .andExpect(jsonPath("$[1].id").value(2))
            .andExpect(jsonPath("$[1].lastInterestAppliedDate").value(nullValue()))
            .andExpect(jsonPath("$[1].withdrawals").isEmpty)
    }

    @Test
    fun `accepts an explicit balance date`() {
        mockMvc.perform(
            put("/api/time-deposits/balances")
                .param("asOfDate", "2024-02-16")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].balance").value(1000.83))
            .andExpect(jsonPath("$[1].balance").value(2500.00))
    }

    @Test
    fun `uses today when the balance date is omitted`() {
        mockMvc.perform(put("/api/time-deposits/balances"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
    }
}
