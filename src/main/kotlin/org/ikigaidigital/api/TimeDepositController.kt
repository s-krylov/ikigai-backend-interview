package org.ikigaidigital.api

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.slf4j.LoggerFactory
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.time.LocalDate

@RestController
@RequestMapping("/api/time-deposits")
@Tag(name = "Time deposits")
class TimeDepositController {

    @GetMapping
    @Operation(summary = "Retrieve all time deposits")
    fun getTimeDeposits(): List<TimeDepositResponse> = deposits

    @PutMapping("/balances")
    @Operation(summary = "Update the balances of all time deposits")
    fun updateBalances(
        @Parameter(description = "Balance date in YYYY-MM-DD format; defaults to today", example = "2024-02-16")
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        asOfDate: LocalDate?
    ): List<TimeDepositResponse> {
        val effectiveDate = asOfDate ?: LocalDate.now()
        logger.debug("Returning hardcoded balances for {}", effectiveDate)
        return deposits
    }

    companion object {
        private val logger = LoggerFactory.getLogger(TimeDepositController::class.java)

        private val deposits = listOf(
            TimeDepositResponse(
                id = 1,
                planType = "basic",
                balance = BigDecimal("1000.83"),
                openedDate = LocalDate.parse("2024-01-01"),
                lastInterestAppliedDate = LocalDate.parse("2024-02-01"),
                withdrawals = listOf(
                    WithdrawalResponse(
                        id = 1,
                        timeDepositId = 1,
                        amount = BigDecimal("50.00"),
                        date = LocalDate.parse("2024-02-10")
                    )
                )
            ),
            TimeDepositResponse(
                id = 2,
                planType = "premium",
                balance = BigDecimal("2500.00"),
                openedDate = LocalDate.parse("2024-01-15"),
                lastInterestAppliedDate = null,
                withdrawals = emptyList()
            )
        )
    }
}
