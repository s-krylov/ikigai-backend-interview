package org.ikigaidigital

import org.assertj.core.api.Assertions
import org.junit.jupiter.api.Test
import java.time.LocalDate

class TimeDepositCalculatorTest {
    @Test
    fun updateBalance_Test() {
        val calc = TimeDepositCalculator()
        val plans = listOf(
            TimeDeposit(1, "basic", 1234567.00, LocalDate.of(2024, 1, 1))
        )
        calc.updateBalance(plans, LocalDate.of(2024, 2, 15))
        Assertions.assertThat(1).isEqualTo(1)
    }
}
