package io.miguelsouza.task

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.sql.Timestamp
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(MailTestConfiguration::class)
class TaskAndAdminTests {

    @LocalServerPort private var port: Int = 0
    @Autowired private lateinit var json: ObjectMapper
    @Autowired private lateinit var jdbc: JdbcTemplate
    @Autowired private lateinit var mailbox: TestMailbox
    private val client = HttpClient.newHttpClient()
    private val password = "Initial-Test-Password"

    @Test
    fun `tasks support CRUD scoped to authenticated owner and standardized error responses`() {
        val unauthenticated = get("/tasks").expect(401)
        assertApiErrorShape(payload(unauthenticated), 401, "/tasks")

        val ownerEmail = activeAccount()
        val otherEmail = activeAccount()
        val ownerToken = session(ownerEmail)
        val otherToken = session(otherEmail)

        post("/tasks", mapOf("title" to " ", "description" to "valid"), ownerToken).expect(400)

        val created = payload(
            post(
                "/tasks",
                mapOf("title" to "  Refatorar API  ", "description" to "  Aplicar SOLID e Clean Code  "),
                ownerToken
            ).expect(201)
        )
        val taskId = created.required("id").asLong()
        assertEquals("Refatorar API", created.required("title").asString())
        assertEquals("Aplicar SOLID e Clean Code", created.required("description").asString())
        assertFalse(created.required("completed").asBoolean())

        val ownerTasks = payload(get("/tasks", ownerToken).expect(200))
        assertEquals(1, ownerTasks.size())
        assertEquals(taskId, ownerTasks[0].required("id").asLong())

        val otherTasks = payload(get("/tasks", otherToken).expect(200))
        assertEquals(0, otherTasks.size())

        val forbiddenComplete = patch("/tasks/$taskId/complete", otherToken).expect(404)
        assertApiErrorShape(payload(forbiddenComplete), 404, "/tasks/$taskId/complete")

        delete("/tasks/$taskId", otherToken).expect(404)

        val completed = payload(patch("/tasks/$taskId/complete", ownerToken).expect(200))
        assertTrue(completed.required("completed").asBoolean())

        delete("/tasks/$taskId", ownerToken).expect(204)
        delete("/tasks/$taskId", ownerToken).expect(404)
        assertEquals(0, payload(get("/tasks", ownerToken).expect(200)).size())
    }

    @Test
    fun `admin can list users and unblocking resets brute-force failure window without erasing history`() {
        val regularEmail = activeAccount()
        val regularToken = session(regularEmail)

        val forbidden = get("/auth/admin/users", regularToken).expect(403)
        assertApiErrorShape(payload(forbidden), 403, "/auth/admin/users")

        val adminEmail = activeAccount()
        grantAdminRole(adminEmail)
        val adminToken = session(adminEmail)

        val targetEmail = activeAccount()
        val targetSession = session(targetEmail)
        val targetUserId = requireNotNull(
            jdbc.queryForObject("select id_usuario from usuario where email = ?", Long::class.java, targetEmail)
        )

        val usersPayload = payload(get("/auth/admin/users", adminToken).expect(200))
        assertTrue(usersPayload.any { it.required("email").asString() == targetEmail })

        // 4 falhas seguidas de 1 login bem-sucedido não devem acumular para bloquear no próximo erro isolado
        repeat(4) { login(targetEmail, "Wrong-Password-123").expect(401) }
        session(targetEmail)
        login(targetEmail, "Wrong-Password-123").expect(401)
        assertEquals("ACTIVE", userStatus(targetEmail))

        // Mais 4 falhas (totalizando 5 após o último login válido) bloqueiam a conta e revogam sessões
        repeat(4) { login(targetEmail, "Wrong-Password-123").expect(401) }
        assertEquals("BLOCKED", userStatus(targetEmail))
        get("/auth/me", targetSession).expect(401)
        login(targetEmail, password).expect(401)

        // Admin desbloqueia a conta
        patch("/auth/admin/users/$targetUserId/unblock", adminToken).expect(204)
        assertEquals("ACTIVE", userStatus(targetEmail))
        assertNotNull(
            jdbc.queryForObject(
                "select desbloqueado_em from usuario where id_usuario = ?",
                Timestamp::class.java,
                targetUserId
            )
        )

        // Histórico de tentativas falhas é preservado, mas 1 erro após o desbloqueio não rebloqueia imediatamente
        val historicalFailures = requireNotNull(
            jdbc.queryForObject(
                "select count(*) from tentativa_login where email = ? and sucesso = false",
                Int::class.java,
                targetEmail
            )
        )
        assertTrue(historicalFailures >= 9)

        login(targetEmail, "Wrong-Password-123").expect(401)
        assertEquals("ACTIVE", userStatus(targetEmail))
        login(targetEmail, password).expect(200)
    }

    private fun userStatus(email: String): String = requireNotNull(
        jdbc.queryForObject("select status from usuario where email = ?", String::class.java, email)
    )

    private fun grantAdminRole(email: String) {
        jdbc.update(
            """insert into usuario_papel (id_usuario, id_papel)
               select u.id_usuario, p.id_papel
               from usuario u, papel p
               where u.email = ? and p.nome = 'ROLE_ADMIN'""",
            email
        )
    }

    private fun assertApiErrorShape(node: JsonNode, expectedStatus: Int, expectedPath: String) {
        assertEquals(expectedStatus, node.required("status").asInt())
        assertEquals(expectedPath, node.required("path").asString())
        assertTrue(node.hasNonNull("timestamp"))
        assertTrue(node.hasNonNull("error"))
        assertTrue(node.hasNonNull("message"))
    }

    private fun activeAccount(): String {
        val email = "${UUID.randomUUID()}@example.test"
        register(email).expect(202)
        verify(mailbox.takeToken(email, "/auth/verify-email")).expect(204)
        return email
    }

    private fun session(email: String): String =
        payload(login(email).expect(200)).required("accessToken").asString()

    private fun register(email: String) =
        post("/auth/register", mapOf("name" to "Test User", "email" to email, "password" to password))

    private fun login(email: String, inputPassword: String = password) =
        post("/auth/login", mapOf("email" to email, "password" to inputPassword))

    private fun verify(token: String) = post("/auth/verify-email", mapOf("token" to token))

    private fun post(path: String, data: Map<String, String> = emptyMap(), bearer: String? = null): HttpResponse<String> =
        client.send(
            request(path, bearer).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data))).build(),
            HttpResponse.BodyHandlers.ofString()
        )

    private fun get(path: String, bearer: String? = null): HttpResponse<String> =
        client.send(request(path, bearer).GET().build(), HttpResponse.BodyHandlers.ofString())

    private fun patch(path: String, bearer: String? = null): HttpResponse<String> =
        client.send(
            request(path, bearer).method("PATCH", HttpRequest.BodyPublishers.noBody()).build(),
            HttpResponse.BodyHandlers.ofString()
        )

    private fun delete(path: String, bearer: String? = null): HttpResponse<String> =
        client.send(request(path, bearer).DELETE().build(), HttpResponse.BodyHandlers.ofString())

    private fun request(path: String, bearer: String?): HttpRequest.Builder =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:$port$path")).timeout(Duration.ofSeconds(30)).apply {
            if (bearer != null) header("Authorization", "Bearer $bearer")
        }

    private fun HttpResponse<String>.expect(expectedStatus: Int): HttpResponse<String> = apply {
        assertEquals(expectedStatus, statusCode(), "${request().method()} ${request().uri().path}")
    }

    private fun payload(response: HttpResponse<String>): JsonNode = json.readTree(response.body())
}
