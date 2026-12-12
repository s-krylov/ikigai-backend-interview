package org.ikigaidigital

import org.assertj.core.api.Assertions
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate

class TimeDepositCalculatorTest {
    
    private val calc = TimeDepositCalculator()

    @Test
    fun updateBalance_Test() {
        val plans = listOf(
            TimeDeposit(1, "basic", 1234567.00, LocalDate.parse("2024-01-01"))
        )
        calc.updateBalance(plans, LocalDate.parse("2024-02-15"))
        assertThat(1).isEqualTo(1)
    }

    @ParameterizedTest
    @CsvSource(
        "basic, 2024-01-31, 1000.00",
        "basic, 2024-02-01, 1000.83",
        "student, 2024-01-31, 1000.00",
        "student, 2024-02-01, 1002.50",
        "student, 2024-12-31, 1002.50",
        "student, 2025-01-01, 1000.00",
        "premium, 2024-02-15, 1000.00",
        "premium, 2024-02-16, 1004.17",
        "vip, 2024-02-16, 1000.00"
    )
    fun updateBalance_PlanBoundaries(planType: String, asOfDate: String, expectedBalance: Double) {
        val deposit = TimeDeposit(2, planType, 1000.00, LocalDate.parse("2024-01-01"))

        calc.updateBalance(listOf(deposit), LocalDate.parse(asOfDate))

        assertThat(deposit.balance).isEqualTo(expectedBalance)
    }

    @Test
    fun updateBalance_HalfUpBoundary_RoundsUp() {
        val deposit = TimeDeposit(3, "basic", 54.00, LocalDate.parse("2024-01-01"))

        calc.updateBalance(listOf(deposit), LocalDate.parse("2024-02-01"))

        assertThat(deposit.balance).isEqualTo(54.05)
    }

    @Test
    fun updateBalance_PositiveInterest_ReplacesLastInterestAppliedDate() {
        val asOfDate = LocalDate.parse("2024-02-01")
        val deposit = TimeDeposit(
            4,
            "basic",
            1000.00,
            LocalDate.parse("2024-01-01"),
            LocalDate.parse("2023-12-01")
        )

        calc.updateBalance(listOf(deposit), asOfDate)

        assertThat(deposit.lastInterestAppliedDate).isEqualTo(asOfDate)
    }

    @Test
    fun updateBalance_ZeroInterest_PreservesLastInterestAppliedDate() {
        val previousDate = LocalDate.parse("2023-12-01")
        val deposit = TimeDeposit(
            5,
            "basic",
            1000.00,
            LocalDate.parse("2024-01-01"),
            previousDate
        )

        calc.updateBalance(listOf(deposit), LocalDate.parse("2024-01-31"))

        assertThat(deposit).satisfies({ result ->
            assertThat(result.balance).isEqualTo(1000.00)
            assertThat(result.lastInterestAppliedDate).isEqualTo(previousDate)
        })
    }

    @Test
    fun updateBalance_PositiveInterestRoundedToZero_UpdatesDateWithoutChangingBalance() {
        val asOfDate = LocalDate.parse("2024-02-01")
        val deposit = TimeDeposit(6, "basic", 0.01, LocalDate.parse("2024-01-01"))

        calc.updateBalance(listOf(deposit), asOfDate)

        assertThat(deposit).satisfies({ result ->
            assertThat(result.balance).isEqualTo(0.01)
            assertThat(result.lastInterestAppliedDate).isEqualTo(asOfDate)
        })
    }

    @Test
    fun updateBalance_EmptyList_DoesNothing() {
        val plans = emptyList<TimeDeposit>()

        calc.updateBalance(plans, LocalDate.parse("2024-02-01"))

        assertThat(plans).isEmpty()
    }

    @Test
    fun updateBalance_MultipleDeposits_UpdatesEachDepositIndependently() {
        val plans = listOf(
            TimeDeposit(7, "basic", 1000.00, LocalDate.parse("2024-01-01")),
            TimeDeposit(8, "student", 1000.00, LocalDate.parse("2024-01-01")),
            TimeDeposit(9, "premium", 1000.00, LocalDate.parse("2024-01-01")),
            TimeDeposit(10, "vip", 1000.00, LocalDate.parse("2024-01-01"))
        )

        calc.updateBalance(plans, LocalDate.parse("2024-02-16"))

        assertThat(plans)
            .extracting<Pair<String, Double>>({ it.planType to it.balance })
            .containsExactly(
                "basic" to 1000.83,
                "student" to 1002.50,
                "premium" to 1004.17,
                "vip" to 1000.00
            )
    }
}
