package org.ikigaidigital.persistence

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.dao.DataAccessException
import org.springframework.jdbc.core.JdbcTemplate
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.math.BigDecimal
import java.time.LocalDate

@SpringBootTest
@Testcontainers
class TimeDepositRepositoryTest {

    @Autowired
    private lateinit var repository: TimeDepositRepository

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @BeforeEach
    fun removeAdditionalDeposit() {
        jdbcTemplate.update(DELETE_ADDITIONAL_WITHDRAWALS)
        jdbcTemplate.update(DELETE_ADDITIONAL_DEPOSIT)
    }

    @ParameterizedTest
    @ValueSource(strings = [
        "999999999999.99",
        "999999999999.98",
        "0.00",
        "-999999999999.99"
    ])
    fun `preserves supported balances`(balance: String) {
        insertDeposit(balance)

        val deposit = repository.findAll().single { it.id == 3 }

        assertThat(BigDecimal.valueOf(deposit.balance)).isEqualByComparingTo(balance)
    }

    @ParameterizedTest
    @ValueSource(strings = [
        "1000000000000.00",
        "-1000000000000.00",
        "99999999999999999.99"
    ])
    fun `database rejects balances outside the supported limits`(balance: String) {
        assertThatThrownBy { insertDeposit(balance) }
            .isInstanceOf(DataAccessException::class.java)
    }

    @Test
    fun `filters deposits due for monthly update in the database`() {
        val recent = repository.findDueForUpdate(LocalDate.parse("2024-02-15"))
        val exactlyOneMonth = repository.findDueForUpdate(LocalDate.parse("2024-03-01"))

        assertThat(recent.map { it.id }).containsExactly(2)
        assertThat(exactlyOneMonth.map { it.id }).containsExactly(1, 2)
    }

    private fun insertDeposit(balance: String) {
        jdbcTemplate.update(INSERT_ADDITIONAL_DEPOSIT, BigDecimal(balance))
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:16-alpine")

        private const val DELETE_ADDITIONAL_WITHDRAWALS = "DELETE FROM withdrawals WHERE \"timeDepositId\" >= 3"
        private const val DELETE_ADDITIONAL_DEPOSIT = "DELETE FROM \"timeDeposits\" WHERE id >= 3"
        private const val INSERT_ADDITIONAL_DEPOSIT = """
            INSERT INTO "timeDeposits" (id, "planType", balance, "openedDate", "lastInterestAppliedDate")
            VALUES (3, 'basic', ?, DATE '2024-01-01', NULL)
        """
    }
}
