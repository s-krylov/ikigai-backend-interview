package org.ikigaidigital.persistence

import org.ikigaidigital.TimeDeposit
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository
import java.time.LocalDate

@Repository
class JdbcTimeDepositRepository(private val jdbcTemplate: JdbcTemplate) : TimeDepositRepository {
    private val rowMapper = RowMapper<TimeDeposit> { resultSet, _ ->
        TimeDeposit(
            id = resultSet.getInt("id"),
            planType = resultSet.getString("planType"),
            balance = resultSet.getDouble("balance"),
            openedDate = resultSet.getObject("openedDate", LocalDate::class.java),
            lastInterestAppliedDate = resultSet.getObject("lastInterestAppliedDate", LocalDate::class.java)
        )
    }

    override fun findAll(): List<TimeDeposit> = jdbcTemplate.query(FIND_ALL, rowMapper)

    override fun findDueForUpdate(asOfDate: LocalDate): List<TimeDeposit> = jdbcTemplate.query(
        FIND_DUE_FOR_UPDATE,
        rowMapper,
        asOfDate.minusMonths(1)
    )

    override fun updateBalances(deposits: List<TimeDeposit>) {
        if (deposits.isEmpty()) return
        val updatedRows = jdbcTemplate.batchUpdate(
            UPDATE_BALANCES,
            deposits.map { arrayOf<Any?>(it.balance, it.lastInterestAppliedDate, it.id) }
        )
        require(updatedRows.all { it == 1 }) {
            "Expected to update each deposit exactly once, got ${updatedRows.contentToString()}"
        }
    }

    companion object {
        private const val FIND_ALL = """
            SELECT id, "planType", balance, "openedDate", "lastInterestAppliedDate"
            FROM "timeDeposits"
            ORDER BY id
        """

        private const val FIND_DUE_FOR_UPDATE = """
            SELECT id, "planType", balance, "openedDate", "lastInterestAppliedDate"
            FROM "timeDeposits"
            WHERE "lastInterestAppliedDate" IS NULL
               OR "lastInterestAppliedDate" <= ?
            ORDER BY id
            FOR UPDATE
        """

        private const val UPDATE_BALANCES = """
            UPDATE "timeDeposits"
            SET balance = ?, "lastInterestAppliedDate" = ?
            WHERE id = ?
        """
    }
}
