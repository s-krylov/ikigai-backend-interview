package org.ikigaidigital

import org.assertj.core.api.Assertions.assertThat
import org.flywaydb.core.Flyway
import org.flywaydb.core.api.MigrationState
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@SpringBootTest
@Testcontainers
class TimeDepositApplicationTest {

    @Autowired
    private lateinit var flyway: Flyway

    @Test
    fun `context loads and flyway migrates the schema`() {
        val appliedMigrations = flyway.info().applied()

        assertThat(appliedMigrations).hasSize(1)
        assertThat(appliedMigrations[0].version.version).isEqualTo("1")
        assertThat(appliedMigrations[0].state).isEqualTo(MigrationState.SUCCESS)
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:16-alpine")
    }
}
