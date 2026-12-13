package org.ikigaidigital.service

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.ikigaidigital.persistence.TimeDepositRepository
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.dao.DataAccessException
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
    private lateinit var timeDepositRepository: TimeDepositRepository

    @Test
    fun `rolls back earlier updates when a later deposit update fails`() {
        val depositsBeforeUpdate = timeDepositRepository.findAll()

        assertThatThrownBy { timeDepositService.updateBalances(LocalDate.parse("2100-02-16")) }
            .isInstanceOf(DataAccessException::class.java)

        assertThat(timeDepositRepository.findAll()).isEqualTo(depositsBeforeUpdate)
    }

    @Test
    fun `rolls back when interest exceeds the database balance precision`() {
        val depositsBeforeUpdate = timeDepositRepository.findAll()

        assertThatThrownBy { timeDepositService.updateBalances(LocalDate.parse("2100-02-01")) }
            .isInstanceOf(DataAccessException::class.java)

        assertThat(timeDepositRepository.findAll()).isEqualTo(depositsBeforeUpdate)
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:16-alpine")
    }
}
