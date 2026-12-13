package org.ikigaidigital.persistence

import org.ikigaidigital.TimeDeposit
import java.time.LocalDate

interface TimeDepositRepository {
    fun findAll(): List<TimeDeposit>

    fun findDueForUpdate(asOfDate: LocalDate): List<TimeDeposit>

    fun updateBalances(deposits: List<TimeDeposit>)
}
