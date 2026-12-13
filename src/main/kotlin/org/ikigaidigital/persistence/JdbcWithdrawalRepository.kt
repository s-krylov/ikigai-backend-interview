package org.ikigaidigital.persistence

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.time.LocalDate

@Repository
class JdbcWithdrawalRepository(private val jdbcTemplate: JdbcTemplate) : WithdrawalRepository {

    override fun findAll(): List<Withdrawal> = jdbcTemplate.query(FIND_ALL) { resultSet, _ ->
        Withdrawal(
            id = resultSet.getInt("id"),
            timeDepositId = resultSet.getInt("timeDepositId"),
            amount = resultSet.getBigDecimal("amount"),
            date = resultSet.getObject("date", LocalDate::class.java)
        )
    }

    companion object {
        private const val FIND_ALL = """
            SELECT id, "timeDepositId", amount, date
            FROM withdrawals
            ORDER BY id
        """
    }
}
