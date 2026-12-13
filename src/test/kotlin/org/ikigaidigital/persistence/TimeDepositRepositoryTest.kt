package org.ikigaidigital.persistence

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.ikigaidigital.TimeDeposit
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import java.sql.ResultSet
import java.time.LocalDate

class TimeDepositRepositoryTest {
    private val jdbcTemplate = mock(JdbcTemplate::class.java)
    private val repository = JdbcTimeDepositRepository(jdbcTemplate)

    @Test
    fun `maps a deposit row when finding all deposits`() {
        val resultSet = depositResultSet()
        `when`(jdbcTemplate.query(anyString(), any<RowMapper<TimeDeposit>>())).thenAnswer { invocation ->
            val mapper = invocation.getArgument<RowMapper<TimeDeposit>>(1)
            listOf(mapper.mapRow(resultSet, 0))
        }

        val deposits = repository.findAll()

        assertThat(deposits).containsExactly(testDeposit)
    }

    @Test
    fun `passes the month threshold and lock clause when finding due deposits`() {
        val asOfDate = LocalDate.parse("2024-03-16")
        val threshold = asOfDate.minusMonths(1)
        `when`(jdbcTemplate.query(anyString(), any<RowMapper<TimeDeposit>>(), eq(threshold)))
            .thenReturn(emptyList())

        repository.findDueForUpdate(asOfDate)

        val sql = ArgumentCaptor.forClass(String::class.java)
        verify(jdbcTemplate).query(sql.capture(), any<RowMapper<TimeDeposit>>(), eq(threshold))
        assertThat(sql.value)
            .contains("lastInterestAppliedDate")
            .contains("FOR UPDATE")
    }

    @Test
    fun `batch updates all deposit fields`() {
        `when`(jdbcTemplate.batchUpdate(anyString(), any<List<Array<Any?>>>())).thenReturn(intArrayOf(1))

        repository.updateBalances(listOf(testDeposit))

        val invocation = mockingDetails(jdbcTemplate).invocations
            .single { it.method.name == "batchUpdate" }
        val arguments = (invocation.arguments[1] as List<Array<Any?>>).single()
        assertThat(arguments[0]).isEqualTo(testDeposit.balance)
        assertThat(arguments[1]).isEqualTo(testDeposit.lastInterestAppliedDate)
        assertThat(arguments[2]).isEqualTo(testDeposit.id)
    }

    @Test
    fun `does not execute a batch update for an empty list`() {
        repository.updateBalances(emptyList())

        verifyNoInteractions(jdbcTemplate)
    }

    @Test
    fun `rejects a batch update when a row is not updated`() {
        `when`(jdbcTemplate.batchUpdate(anyString(), any<List<Array<Any?>>>())).thenReturn(intArrayOf(0))

        assertThatThrownBy { repository.updateBalances(listOf(testDeposit)) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("Expected to update each deposit exactly once")
    }

    private fun depositResultSet(): ResultSet {
        val resultSet = mock(ResultSet::class.java)
        `when`(resultSet.getInt("id")).thenReturn(testDeposit.id)
        `when`(resultSet.getString("planType")).thenReturn(testDeposit.planType)
        `when`(resultSet.getDouble("balance")).thenReturn(testDeposit.balance)
        `when`(resultSet.getObject("openedDate", LocalDate::class.java)).thenReturn(testDeposit.openedDate)
        `when`(resultSet.getObject("lastInterestAppliedDate", LocalDate::class.java))
            .thenReturn(testDeposit.lastInterestAppliedDate)
        return resultSet
    }

    companion object {
        private val testDeposit = TimeDeposit(
            id = 1,
            planType = "basic",
            balance = 1000.83,
            openedDate = LocalDate.parse("2024-01-01"),
            lastInterestAppliedDate = LocalDate.parse("2024-02-01")
        )
    }
}
