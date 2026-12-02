package io.miguelsouza.task

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.sql.Timestamp
import java.time.Duration
import java.time.Instant
import java.util.HexFormat
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(MailTestConfiguration::class)
class TaskApplicationTests {

    @LocalServerPort private var port: Int = 0
    @Autowired private lateinit var json: ObjectMapper
    @Autowired private lateinit var jdbc: JdbcTemplate
    @Autowired private lateinit var mailbox: TestMailbox
    @Autowired private lateinit var passwords: PasswordEncoder
    private val client = HttpClient.newHttpClient()
    private val password = "Initial-Test-Password"
    private val newPassword = "Updated-Test-Password"

    @Test
    fun `registration validates input, encodes the password and enforces unique email in the database`() {
        val email = newEmail()
        register(email, name = " ", inputPassword = "short").expect(400)
        register("invalid-address").expect(400)
        register(email, inputPassword = "é".repeat(37)).expect(400)
        val registration = payload(register(email.uppercase()).expect(202))
        assertEquals(email, registration.required("email").asString())
        assertEquals("PENDING_VERIFICATION", registration.required("status").asString())
        assertEquals(setOf("userId", "email", "status"), registration.propertyNames().toSet())
        register(email).expect(409)

        val storedHash = requireNotNull(jdbc.queryForObject(
            "select senha_hash from usuario where email = ?", String::class.java, email
        ))
        assertTrue(passwords.matches(password, storedHash))
        assertTrue(storedHash != password)
        assertFailsWith<DataIntegrityViolationException> {
            jdbc.update(
                """insert into usuario (nome, email, senha_hash, status, criado_em, atualizado_em)
                   select nome, email, senha_hash, status, criado_em, atualizado_em from usuario where email = ?""",
                email
            )
        }
    }

    @Test
    fun `verification rejects expired and reused tokens including simultaneous requests`() {
        val email = newEmail()
        register(email).expect(202)
        val expired = mailbox.takeToken(email, "/auth/verify-email")
        val past = Timestamp.from(Instant.now().minusSeconds(60))
        assertEquals(1, jdbc.update("update verificacao_email set expira_em = ? where token_hash = ?", past, hash(expired)))
        verify(expired).expect(400)
        login(email).expect(401)

        val resend = post("/auth/email-verification/request", mapOf("email" to email)).expect(202)
        assertEquals(setOf("message"), payload(resend).propertyNames().toSet())
        val token = mailbox.takeToken(email, "/auth/verify-email")
        assertTrue(token != expired)
        assertEquals(1, count("select count(*) from verificacao_email where token_hash = ?", hash(token)))
        assertEquals(listOf(204, 400), concurrentStatuses { verify(token) })
        verify(token).expect(400)
        login(email).expect(200)
    }

    @Test
    fun `sessions coexist and logout revokes only the presented bearer`() {
        val email = activeAccount()
        val first = session(email)
        val second = session(email)
        assertTrue(first != second)
        val profile = payload(get("/auth/me", first).expect(200))
        assertEquals(email, profile.required("email").asString())
        assertEquals(setOf("id", "name", "email", "roles"), profile.propertyNames().toSet())
        get("/auth/me", second).expect(200)
        get("/auth/admin/users", second).expect(403)
        get("/tasks", second).expect(200)
        get("/auth/me").expect(401)
        post("/auth/logout", bearer = first).expect(204)
        get("/auth/me", first).expect(401)
        post("/auth/logout", bearer = first).expect(401)
        get("/auth/me", second).expect(200)
        assertEquals(1, count("select count(*) from sessao_usuario where token_hash = ? and revogado_em is not null", hash(first)))
        assertEquals(1, count("select count(*) from sessao_usuario where token_hash = ? and revogado_em is null", hash(second)))
    }

    @Test
    fun `login records known and unknown attempts with indistinguishable failure messages`() {
        val email = newEmail()
        val unknown = newEmail()
        register(email).expect(202)
        val pendingFailure = payload(login(email).expect(401)).required("message")
        val unknownFailure = payload(login(unknown).expect(401)).required("message")
        verify(mailbox.takeToken(email, "/auth/verify-email")).expect(204)
        val wrongPassword = payload(login(email, "Incorrect-Test-Password").expect(401)).required("message")
        assertEquals(unknownFailure, pendingFailure)
        assertEquals(unknownFailure, wrongPassword)
        login(email).expect(200)
        assertEquals(1, count("select count(*) from tentativa_login where email = ? and id_usuario is null and sucesso = false", unknown))
        assertEquals(2, count("select count(*) from tentativa_login where email = ? and id_usuario is not null and sucesso = false", email))
        assertEquals(1, count("select count(*) from tentativa_login where email = ? and id_usuario is not null and sucesso = true", email))
    }

    @Test
    fun `password reset is private, consumes a valid token once and revokes all previous sessions`() {
        val email = activeAccount()
        val first = session(email)
        val second = session(email)
        val unknown = requestReset(newEmail()).expect(202)
        val known = requestReset(email).expect(202)
        assertEquals(setOf("message"), payload(known).propertyNames().toSet())
        assertEquals(payload(unknown), payload(known))
        val expired = mailbox.takeToken(email, "/auth/password-reset/confirm")
        assertEquals(1, jdbc.update("update redefinicao_senha set expira_em = ? where token_hash = ?",
            Timestamp.from(Instant.now().minusSeconds(60)), hash(expired)))
        confirmReset(expired).expect(400)
        get("/auth/me", first).expect(200)
        requestReset(email).expect(202)
        val token = mailbox.takeToken(email, "/auth/password-reset/confirm")
        assertTrue(token != expired)
        assertEquals(1, count("select count(*) from redefinicao_senha where token_hash = ?", hash(token)))
        assertEquals(listOf(204, 400), concurrentStatuses { confirmReset(token) })
        confirmReset(token).expect(400)
        get("/auth/me", first).expect(401)
        get("/auth/me", second).expect(401)
        login(email).expect(401)
        login(email, newPassword).expect(200)
    }

    private fun activeAccount(): String {
        val email = newEmail()
        register(email).expect(202)
        verify(mailbox.takeToken(email, "/auth/verify-email")).expect(204)
        return email
    }

    private fun session(email: String): String {
        val response = login(email).expect(200)
        assertTrue(response.headers().allValues("Set-Cookie").isEmpty())
        val result = payload(response)
        assertEquals("Bearer", result.required("tokenType").asString())
        return result.required("accessToken").asString()
    }

    private fun register(email: String, name: String = "Test User", inputPassword: String = password) =
        post("/auth/register", mapOf("name" to name, "email" to email, "password" to inputPassword))

    private fun login(email: String, inputPassword: String = password) =
        post("/auth/login", mapOf("email" to email, "password" to inputPassword))

    private fun verify(token: String) = post("/auth/verify-email", mapOf("token" to token))
    private fun requestReset(email: String) = post("/auth/password-reset/request", mapOf("email" to email))
    private fun confirmReset(token: String) =
        post("/auth/password-reset/confirm", mapOf("token" to token, "newPassword" to newPassword))

    private fun post(path: String, data: Map<String, String> = emptyMap(), bearer: String? = null): HttpResponse<String> {
        val request = request(path, bearer).header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data))).build()
        return client.send(request, HttpResponse.BodyHandlers.ofString())
    }

    private fun get(path: String, bearer: String? = null): HttpResponse<String> =
        client.send(request(path, bearer).GET().build(), HttpResponse.BodyHandlers.ofString())

    private fun request(path: String, bearer: String?): HttpRequest.Builder =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:$port$path")).timeout(Duration.ofSeconds(30)).apply {
            if (bearer != null) header("Authorization", "Bearer $bearer")
        }

    private fun concurrentStatuses(call: () -> HttpResponse<String>): List<Int> {
        val workers = Executors.newFixedThreadPool(2)
        val ready = CyclicBarrier(2)
        try {
            val requests = List(2) {
                workers.submit(Callable {
                    ready.await(10, TimeUnit.SECONDS)
                    call().statusCode()
                })
            }
            return requests.map { it.get(35, TimeUnit.SECONDS) }.sorted()
        } finally {
            workers.shutdownNow()
        }
    }

    private fun HttpResponse<String>.expect(expectedStatus: Int): HttpResponse<String> = apply {
        assertEquals(expectedStatus, statusCode(), "${request().method()} ${request().uri().path}")
    }

    private fun payload(response: HttpResponse<String>): JsonNode = json.readTree(response.body())
    private fun count(sql: String, parameter: String): Int = requireNotNull(jdbc.queryForObject(sql, Int::class.java, parameter))
    private fun hash(token: String): String = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.toByteArray()))
    private fun newEmail(): String = "${UUID.randomUUID()}@example.test"

}
