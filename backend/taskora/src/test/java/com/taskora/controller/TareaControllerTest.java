package com.taskora.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.taskora.config.TaskoraSecurityConfig;
import com.taskora.dto.CollaboratorResponse;
import com.taskora.dto.PhaseResponse;
import com.taskora.dto.TaskResponse;
import com.taskora.exception.ForbiddenOperationException;
import com.taskora.exception.ResourceNotFoundException;
import com.taskora.exception.TaskoraExceptionAdvice;
import com.taskora.model.EstadoTarea;
import com.taskora.model.RolTarea;
import com.taskora.model.Usuario;
import com.taskora.security.JwtService;
import com.taskora.security.TaskoraUserDetailsService;
import com.taskora.security.TaskoraUserPrincipal;
import com.taskora.service.TareaService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = TareaController.class)
@Import({TaskoraSecurityConfig.class, TaskoraExceptionAdvice.class})
class TareaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TareaService tareaService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private TaskoraUserDetailsService userDetailsService;

    private TaskoraUserPrincipal principal;
    private TaskResponse sampleTask;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
        Usuario userEntity = new Usuario();
        userEntity.setId(1L);
        userEntity.setNombre("Julian Lozano");
        userEntity.setEmail("julian@taskora.com");
        userEntity.setPasswordHash("hashed");
        userEntity.setActivo(true);
        principal = new TaskoraUserPrincipal(userEntity);

        futureDate = LocalDate.now().plusDays(5);
        sampleTask = new TaskResponse(
                1L,
                "Implementar API de tareas",
                "Conectar frontend Vanilla con Spring Boot y MySQL",
                "Julian Lozano",
                futureDate,
                EstadoTarea.POR_HACER,
                1L,
                "Julian Lozano",
                null,
                0L,
                1L,
                0L,
                true,
                LocalDateTime.now(),
                LocalDateTime.now());
    }

    @Test
    void listTasksWithoutAuthReturns401WithCorsHeaders() throws Exception {
        mockMvc.perform(get("/api/tasks").header("Origin", "http://127.0.0.1:5500"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5500"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(options("/api/auth/me")
                        .header("Origin", "http://127.0.0.1:5500")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5500"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void listTasksWithFiltersReturns200() throws Exception {
        when(tareaService.listTasks(1L, EstadoTarea.POR_HACER, "API"))
                .thenReturn(List.of(sampleTask));

        mockMvc.perform(get("/api/tasks")
                        .param("estado", "POR HACER")
                        .param("search", "API")
                        .with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].estado").value("POR HACER"))
                .andExpect(jsonPath("$[0].esPropietario").value(true));
    }

    @Test
    void listTasksWithInvalidEstadoReturns400() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("estado", "INVALIDO")
                        .with(user(principal)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createTaskValidReturns201() throws Exception {
        when(tareaService.createTask(any(), eq(1L))).thenReturn(sampleTask);

        String payload = """
                {
                  "nombre": "Implementar API de tareas",
                  "descripcion": "Conectar frontend Vanilla con Spring Boot y MySQL",
                  "asignadoA": "Julian Lozano",
                  "fechaDeEntrega": "%s",
                  "estado": "POR HACER"
                }
                """.formatted(futureDate);

        mockMvc.perform(post("/api/tasks")
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Implementar API de tareas"));
    }

    @Test
    void createTaskInvalidReturns400WithFieldErrors() throws Exception {
        String invalidPayload = """
                {
                  "nombre": "Corto",
                  "descripcion": "Muy corta",
                  "asignadoA": "Julian Lozano",
                  "fechaDeEntrega": "%s",
                  "estado": "POR HACER"
                }
                """.formatted(futureDate);

        mockMvc.perform(post("/api/tasks")
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nombre").exists())
                .andExpect(jsonPath("$.errors.descripcion").exists());
    }

    @Test
    void updateTaskAndStatusReturn200() throws Exception {
        TaskResponse updated = new TaskResponse(
                1L,
                "Implementar API actualizada",
                "Conectar frontend Vanilla con Spring Boot y MySQL",
                "Julian Lozano",
                futureDate,
                EstadoTarea.HECHO,
                1L,
                "Julian Lozano",
                null,
                0L,
                1L,
                0L,
                true,
                LocalDateTime.now(),
                LocalDateTime.now());

        when(tareaService.updateTask(eq(1L), any(), eq(1L))).thenReturn(updated);
        when(tareaService.updateTaskStatus(1L, EstadoTarea.HECHO, 1L)).thenReturn(updated);

        String putPayload = """
                {
                  "nombre": "Implementar API actualizada",
                  "descripcion": "Conectar frontend Vanilla con Spring Boot y MySQL",
                  "asignadoA": "Julian Lozano",
                  "fechaDeEntrega": "%s",
                  "estado": "HECHO"
                }
                """.formatted(futureDate);

        mockMvc.perform(put("/api/tasks/1")
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("HECHO"));

        mockMvc.perform(patch("/api/tasks/1/status")
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado": "HECHO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("HECHO"));
    }

    @Test
    void deleteTaskHandles204And404And403() throws Exception {
        doNothing().when(tareaService).deleteTask(1L, 1L);
        mockMvc.perform(delete("/api/tasks/1").with(user(principal)))
                .andExpect(status().isNoContent());

        doThrow(new ResourceNotFoundException("No se encontró la tarea con id: 999"))
                .when(tareaService).deleteTask(999L, 1L);
        mockMvc.perform(delete("/api/tasks/999").with(user(principal)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        doThrow(new ForbiddenOperationException("Solo el propietario de la tarea puede realizar esta acción."))
                .when(tareaService).deleteTask(2L, 1L);
        mockMvc.perform(delete("/api/tasks/2").with(user(principal)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void addCollaboratorAndCreatePhaseReturn201() throws Exception {
        CollaboratorResponse collaborator = new CollaboratorResponse(
                2L, "Laura Gomez", "laura@taskora.com", RolTarea.COLABORADOR, LocalDateTime.now());
        PhaseResponse phase = new PhaseResponse(
                5L, 1L, 1, "Diseño de base de datos", "Crear esquema MySQL",
                EstadoTarea.POR_HACER, futureDate, LocalDateTime.now(), List.of());

        when(tareaService.addCollaborator(eq(1L), any(), eq(1L))).thenReturn(collaborator);
        when(tareaService.createPhase(eq(1L), any(), eq(1L))).thenReturn(phase);

        mockMvc.perform(post("/api/tasks/1/collaborators")
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "laura@taskora.com"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId").value(2))
                .andExpect(jsonPath("$.rol").value("COLABORADOR"));

        mockMvc.perform(post("/api/tasks/1/phases")
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Diseño de base de datos",
                                  "descripcion": "Crear esquema MySQL",
                                  "fechaDeEntrega": "%s"
                                }
                                """.formatted(futureDate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroFase").value(1))
                .andExpect(jsonPath("$.nombre").value("Diseño de base de datos"));
    }
}
