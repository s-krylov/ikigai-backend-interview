package org.ikigaidigital.service

import org.assertj.core.api.Assertions.assertThat
import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.TimeDepositCalculator
import org.ikigaidigital.persistence.TimeDepositRepository
import org.ikigaidigital.persistence.Withdrawal
import org.ikigaidigital.persistence.WithdrawalRepository
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyList
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import java.math.BigDecimal
import java.time.LocalDate

class TimeDepositServiceTest {
    private val timeDepositRepository = mock(TimeDepositRepository::class.java)
    private val withdrawalRepository = mock(WithdrawalRepository::class.java)
    private val calculator = mock(TimeDepositCalculator::class.java)
    private val service = TimeDepositServiceImpl(timeDepositRepository, withdrawalRepository, calculator)

    @Test
    fun `assembles deposits with their withdrawals`() {
        val basic = deposit(id = 1, lastInterestAppliedDate = LocalDate.parse("2024-02-01"))
        val premium = deposit(id = 2, planType = "premium", lastInterestAppliedDate = null)
        val withdrawal = Withdrawal(1, 1, BigDecimal("50.00"), LocalDate.parse("2024-01-15"))
        `when`(timeDepositRepository.findAll()).thenReturn(listOf(basic, premium))
        `when`(withdrawalRepository.findAll()).thenReturn(listOf(withdrawal))

        val result = service.getTimeDeposits()

        assertThat(result).containsExactly(
            TimeDepositDetails(basic, listOf(withdrawal)),
            TimeDepositDetails(premium, emptyList())
        )
    }

    @Test
    fun `invokes the calculator once per elapsed month for each group`() {
        val asOfDate = LocalDate.parse("2024-03-16")
        val basic = deposit(id = 1, lastInterestAppliedDate = LocalDate.parse("2024-02-01"))
        val premium = deposit(id = 2, planType = "premium", lastInterestAppliedDate = null)
        `when`(timeDepositRepository.findDueForUpdate(asOfDate)).thenReturn(listOf(basic, premium))
        `when`(timeDepositRepository.findAll()).thenReturn(listOf(basic, premium))
        `when`(withdrawalRepository.findAll()).thenReturn(emptyList())

        service.updateBalances(asOfDate)

        verify(calculator).updateBalance(listOf(basic), asOfDate)
        verify(calculator, times(2)).updateBalance(listOf(premium), asOfDate)
        verify(timeDepositRepository).updateBalances(listOf(basic))
        verify(timeDepositRepository).updateBalances(listOf(premium))
    }

    @Test
    fun `skips zero and negative elapsed months`() {
        val asOfDate = LocalDate.parse("2024-03-16")
        val current = deposit(id = 1, lastInterestAppliedDate = LocalDate.parse("2024-03-01"))
        val future = deposit(id = 2, openedDate = LocalDate.parse("2025-01-01"), lastInterestAppliedDate = null)
        `when`(timeDepositRepository.findDueForUpdate(asOfDate)).thenReturn(listOf(current, future))

        service.updateBalances(asOfDate)

        verifyNoInteractions(calculator)
        verify(timeDepositRepository, never()).updateBalances(anyList())
    }

    private fun deposit(
        id: Int,
        planType: String = "basic",
        openedDate: LocalDate = LocalDate.parse("2024-01-01"),
        lastInterestAppliedDate: LocalDate?
    ) = TimeDeposit(
        id = id,
        planType = planType,
        balance = 1000.00,
        openedDate = openedDate,
        lastInterestAppliedDate = lastInterestAppliedDate
    )
}
