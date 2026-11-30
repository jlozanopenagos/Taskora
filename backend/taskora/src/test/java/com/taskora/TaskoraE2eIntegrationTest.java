package com.taskora;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskoraE2eIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void fullAuthTaskSubtaskCollaboratorAndPhaseLifecycle() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String ownerEmail = "owner-" + suffix + "@taskora.test";
        String collabEmail = "collab-" + suffix + "@taskora.test";
        LocalDate futureDate = LocalDate.now().plusDays(5);

        // 1. Acceso sin sesión -> 401
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. Registro de propietario -> 201 + cookie HttpOnly
        MvcResult ownerRegResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Julian Propietario",
                                  "email": "%s",
                                  "password": "password123"
                                }
                                """.formatted(ownerEmail)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.email").value(ownerEmail))
                .andReturn();

        Cookie ownerCookie = ownerRegResult.getResponse().getCookie("taskora_token");
        assertNotNull(ownerCookie);
        assertTrue(ownerCookie.isHttpOnly());

        // 3. Registro duplicado -> 409
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Julian Duplicado",
                                  "email": "%s",
                                  "password": "password123"
                                }
                                """.formatted(ownerEmail)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 4. Login inválido -> 401; Login válido -> 200
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "wrong-password"
                                }
                                """.formatted(ownerEmail)))
                .andExpect(status().isUnauthorized());

        MvcResult ownerLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "password123"
                                }
                                """.formatted(ownerEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value(ownerEmail))
                .andReturn();
        ownerCookie = ownerLoginResult.getResponse().getCookie("taskora_token");
        assertNotNull(ownerCookie);

        // 5. Verificar sesión actual (/api/auth/me) -> 200
        mockMvc.perform(get("/api/auth/me").cookie(ownerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ownerEmail));

        // 6. Validación de creación inválida -> 400
        mockMvc.perform(post("/api/tasks")
                        .cookie(ownerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Corta",
                                  "descripcion": "Muy corta",
                                  "asignadoA": "Julian Lozano",
                                  "fechaDeEntrega": "%s",
                                  "estado": "POR HACER"
                                }
                                """.formatted(futureDate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nombre").exists())
                .andExpect(jsonPath("$.errors.descripcion").exists());

        // 7. Crear tarea principal -> 201
        MvcResult createTaskResult = mockMvc.perform(post("/api/tasks")
                        .cookie(ownerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Integracion Full-Stack E2E",
                                  "descripcion": "Validar persistencia real en MySQL desde MockMvc",
                                  "asignadoA": "Julian Lozano",
                                  "fechaDeEntrega": "%s",
                                  "estado": "POR HACER"
                                }
                                """.formatted(futureDate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.esPropietario").value(true))
                .andReturn();

        Long taskId = extractLongField(createTaskResult.getResponse().getContentAsString(), "id");

        // 8. Filtrar por estado y nombre -> 200
        mockMvc.perform(get("/api/tasks")
                        .cookie(ownerCookie)
                        .param("estado", "POR HACER")
                        .param("search", "Integracion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(taskId));

        // 9. Editar y cambiar estado -> 200
        mockMvc.perform(put("/api/tasks/" + taskId)
                        .cookie(ownerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Integracion Full-Stack Editada",
                                  "descripcion": "Validar persistencia real en MySQL desde MockMvc",
                                  "asignadoA": "Julian Lozano",
                                  "fechaDeEntrega": "%s",
                                  "estado": "EN PROCESO"
                                }
                                """.formatted(futureDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Integracion Full-Stack Editada"));

        mockMvc.perform(patch("/api/tasks/" + taskId + "/status")
                        .cookie(ownerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado": "HECHO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("HECHO"));

        // 10. Crear subtarea y consultarla -> 201 / 200
        mockMvc.perform(post("/api/tasks")
                        .cookie(ownerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Subtarea de verificacion",
                                  "descripcion": "Verificar relacion padre e hija en base de datos",
                                  "asignadoA": "Julian Lozano",
                                  "fechaDeEntrega": "%s",
                                  "estado": "POR HACER",
                                  "tareaPadreId": %d
                                }
                                """.formatted(futureDate, taskId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tareaPadreId").value(taskId));

        mockMvc.perform(get("/api/tasks/" + taskId + "/subtasks").cookie(ownerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 11. Registrar colaborador y probar control de acceso (403 -> agregar -> 200 / 403 en delete)
        MvcResult collabRegResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Laura Colaboradora",
                                  "email": "%s",
                                  "password": "password123"
                                }
                                """.formatted(collabEmail)))
                .andExpect(status().isCreated())
                .andReturn();

        Cookie collabCookie = collabRegResult.getResponse().getCookie("taskora_token");
        assertNotNull(collabCookie);
        Long collabUserId = extractLongField(collabRegResult.getResponse().getContentAsString(), "id");

        mockMvc.perform(get("/api/tasks/" + taskId).cookie(collabCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/tasks/" + taskId + "/collaborators")
                        .cookie(ownerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s"}
                                """.formatted(collabEmail)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId").value(collabUserId));

        mockMvc.perform(get("/api/tasks/" + taskId).cookie(collabCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.esPropietario").value(false));

        mockMvc.perform(delete("/api/tasks/" + taskId).cookie(collabCookie))
                .andExpect(status().isForbidden());

        // 12. Crear fase, asignar colaborador y marcar avance
        MvcResult createPhaseResult = mockMvc.perform(post("/api/tasks/" + taskId + "/phases")
                        .cookie(ownerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Pruebas finales MySQL",
                                  "descripcion": "Validar integridad de datos",
                                  "fechaDeEntrega": "%s"
                                }
                                """.formatted(futureDate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroFase").value(1))
                .andReturn();

        Long phaseId = extractLongField(createPhaseResult.getResponse().getContentAsString(), "id");

        mockMvc.perform(post("/api/tasks/" + taskId + "/phases/" + phaseId + "/assignees")
                        .cookie(ownerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuarioId": %d}
                                """.formatted(collabUserId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId").value(collabUserId));

        mockMvc.perform(patch("/api/tasks/" + taskId + "/phases/" + phaseId + "/assignees/" + collabUserId)
                        .cookie(collabCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"completadoPorUsuario": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completadoPorUsuario").value(true));

        // 13. Eliminar ID inexistente -> 404
        mockMvc.perform(delete("/api/tasks/999999").cookie(ownerCookie))
                .andExpect(status().isNotFound());

        // Simular fin de petición HTTP previa para sincronizar relaciones cascade en PersistenceContext
        entityManager.flush();
        entityManager.clear();

        // 14. Eliminar tarea como propietario -> 204 y luego 404
        mockMvc.perform(delete("/api/tasks/" + taskId).cookie(ownerCookie))
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/tasks/" + taskId).cookie(ownerCookie))
                .andExpect(status().isNotFound());

        // 15. Logout -> 200
        MvcResult logoutResult = mockMvc.perform(post("/api/auth/logout").cookie(ownerCookie))
                .andExpect(status().isOk())
                .andReturn();
        Cookie clearedCookie = logoutResult.getResponse().getCookie("taskora_token");
        assertNotNull(clearedCookie);
        assertEquals(0, clearedCookie.getMaxAge());
    }

    private Long extractLongField(String json, String fieldName) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*(\\d+)").matcher(json);
        assertTrue(matcher.find(), "No se encontró el campo '" + fieldName + "' en: " + json);
        return Long.parseLong(matcher.group(1));
    }
}
