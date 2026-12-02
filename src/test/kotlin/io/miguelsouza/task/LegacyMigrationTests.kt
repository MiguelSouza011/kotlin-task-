package io.miguelsouza.task

import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LegacyMigrationTests {
    @Test
    fun `upgrading a V1 database preserves accounts, sessions and outstanding tokens`() {
        val url = "jdbc:h2:mem:${UUID.randomUUID()};MODE=MySQL;DATABASE_TO_LOWER=TRUE"
        val dataSource = DriverManagerDataSource(url, "sa", "")
        dataSource.connection.use {
            fun configuration() = Flyway.configure().dataSource(dataSource).locations("classpath:db/migration")
            configuration().target("1").load().migrate()
            val sql = JdbcTemplate(dataSource)
            sql.update(
                """insert into usuario (id_usuario, nome, email, senha_hash, status, criado_em, atualizado_em)
                   values (10, 'Fixture', 'fixture@example.test', 'original-hash', 'ACTIVE', current_timestamp, current_timestamp)"""
            )
            val digest = "abcd".repeat(16)
            sql.update(
                """insert into sessao_usuario (id_usuario, token_hash, ip_endereco, expira_em, criado_em, ultima_atividade)
                   values (10, ?, '127.0.0.1', current_timestamp, current_timestamp, current_timestamp)""", digest
            )
            sql.update(
                """insert into verificacao_email (id_usuario, token_hash, expira_em, criado_em)
                   values (10, ?, current_timestamp, current_timestamp)""", digest
            )
            sql.update(
                """insert into redefinicao_senha (id_usuario, token_hash, expira_em, criado_em)
                   values (10, ?, current_timestamp, current_timestamp)""", digest
            )

            val flyway = configuration().load()
            assertTrue(flyway.migrate().migrationsExecuted >= 1)
            flyway.validate()
            assertEquals("original-hash", sql.queryForObject("select senha_hash from usuario where id_usuario = 10", String::class.java))
            for (table in listOf("sessao_usuario", "verificacao_email", "redefinicao_senha")) {
                assertEquals(digest, sql.queryForObject("select token_hash from $table where id_usuario = 10", String::class.java))
            }
        }
    }
}
