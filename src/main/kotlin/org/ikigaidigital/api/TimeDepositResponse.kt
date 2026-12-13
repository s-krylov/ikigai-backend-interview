package org.ikigaidigital.api

import io.swagger.v3.oas.annotations.media.Schema
import org.ikigaidigital.persistence.Withdrawal
import org.ikigaidigital.service.TimeDepositDetails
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

fun TimeDepositDetails.toResponse() = TimeDepositResponse(
    id = deposit.id,
    planType = deposit.planType,
    balance = BigDecimal.valueOf(deposit.balance),
    openedDate = deposit.openedDate,
    lastInterestAppliedDate = deposit.lastInterestAppliedDate,
    withdrawals = withdrawals.map(Withdrawal::toResponse)
)

fun Withdrawal.toResponse() = WithdrawalResponse(
    id = id,
    timeDepositId = timeDepositId,
    amount = amount,
    date = date
)
