package org.ikigaidigital.service

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.dao.DataAccessException
import org.springframework.jdbc.core.JdbcTemplate
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.LocalDate

@SpringBootTest
@Testcontainers
class TimeDepositServiceIntegrationTest {

    @Autowired
    private lateinit var timeDepositService: TimeDepositService

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Test
    fun `rolls back earlier updates when a later deposit update fails`() {
        val depositsBeforeUpdate = currentDeposits()

        assertThatThrownBy { timeDepositService.updateBalances(LocalDate.parse("2024-03-16")) }
            .isInstanceOf(DataAccessException::class.java)

        assertThat(currentDeposits()).isEqualTo(depositsBeforeUpdate)
    }

    @Test
    fun `rolls back when interest exceeds the database balance precision`() {
        val depositsBeforeUpdate = currentDeposits()

        assertThatThrownBy { timeDepositService.updateBalances(LocalDate.parse("2024-03-01")) }
            .isInstanceOf(DataAccessException::class.java)

        assertThat(currentDeposits()).isEqualTo(depositsBeforeUpdate)
    }

    private fun currentDeposits() = jdbcTemplate.queryForList(SELECT_CURRENT_DEPOSITS)

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:16-alpine")

        private const val SELECT_CURRENT_DEPOSITS = """
            SELECT id, balance::text AS balance, "lastInterestAppliedDate"::text AS last_interest_date
            FROM "timeDeposits"
            ORDER BY id
        """
    }
}
