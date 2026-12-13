package org.ikigaidigital.api

import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.time.LocalDate

@Schema(description = "Time deposit with its withdrawals")
data class TimeDepositResponse(
    val id: Int,
    val planType: String,
    val balance: BigDecimal,
    val openedDate: LocalDate,
    @field:Schema(nullable = true)
    val lastInterestAppliedDate: LocalDate?,
    val withdrawals: List<WithdrawalResponse>
)

@Schema(description = "Withdrawal associated with a time deposit")
data class WithdrawalResponse(
    val id: Int,
    val timeDepositId: Int,
    val amount: BigDecimal,
    val date: LocalDate
)
