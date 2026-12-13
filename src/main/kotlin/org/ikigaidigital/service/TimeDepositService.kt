package org.ikigaidigital.service

import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.persistence.Withdrawal
import java.time.LocalDate

interface TimeDepositService {
    fun getTimeDeposits(): List<TimeDepositDetails>

    fun updateBalances(asOfDate: LocalDate): List<TimeDepositDetails>
}

data class TimeDepositDetails(
    val deposit: TimeDeposit,
    val withdrawals: List<Withdrawal>
)
