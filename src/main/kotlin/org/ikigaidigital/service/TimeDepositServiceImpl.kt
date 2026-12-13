package org.ikigaidigital.service

import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.TimeDepositCalculator
import org.ikigaidigital.persistence.TimeDepositRepository
import org.ikigaidigital.persistence.Withdrawal
import org.ikigaidigital.persistence.WithdrawalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Service
class TimeDepositServiceImpl(
    private val timeDepositRepository: TimeDepositRepository,
    private val withdrawalRepository: WithdrawalRepository,
    private val calculator: TimeDepositCalculator
) : TimeDepositService {

    @Transactional(readOnly = true)
    override fun getTimeDeposits(): List<TimeDepositDetails> = loadTimeDeposits()

    @Transactional
    override fun updateBalances(asOfDate: LocalDate): List<TimeDepositDetails> {
        timeDepositRepository.findDueForUpdate(asOfDate)
            .groupBy { monthsToApply(it, asOfDate) }
            .filterKeys { months -> months > 0 }
            .forEach { (months, deposits) ->
                repeat(months) {
                    calculator.updateBalance(deposits, asOfDate)
                }
                timeDepositRepository.updateBalances(deposits)
            }
        return loadTimeDeposits()
    }

    private fun monthsToApply(deposit: TimeDeposit, asOfDate: LocalDate): Int = ChronoUnit.MONTHS
        .between(deposit.lastInterestAppliedDate ?: deposit.openedDate, asOfDate)
        .toInt()

    private fun loadTimeDeposits(): List<TimeDepositDetails> {
        val withdrawalsByDeposit = withdrawalRepository.findAll()
            .groupBy(Withdrawal::timeDepositId)
        return timeDepositRepository.findAll().map { deposit ->
            TimeDepositDetails(deposit, withdrawalsByDeposit[deposit.id].orEmpty())
        }
    }
}
