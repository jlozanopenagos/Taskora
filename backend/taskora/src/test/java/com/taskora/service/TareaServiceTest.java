package com.taskora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskora.dto.AddCollaboratorRequest;
import com.taskora.dto.CollaboratorResponse;
import com.taskora.dto.CreatePhaseRequest;
import com.taskora.dto.CreateTaskRequest;
import com.taskora.dto.PhaseAssigneeResponse;
import com.taskora.dto.PhaseResponse;
import com.taskora.dto.TaskResponse;
import com.taskora.dto.UpdateTaskRequest;
import com.taskora.exception.BusinessRuleException;
import com.taskora.exception.DuplicateResourceException;
import com.taskora.exception.ForbiddenOperationException;
import com.taskora.model.EstadoTarea;
import com.taskora.model.Fase;
import com.taskora.model.FaseUsuario;
import com.taskora.model.RolTarea;
import com.taskora.model.Tarea;
import com.taskora.model.TareaUsuario;
import com.taskora.model.Usuario;
import com.taskora.repository.FaseRepository;
import com.taskora.repository.FaseUsuarioRepository;
import com.taskora.repository.TareaRepository;
import com.taskora.repository.TareaUsuarioRepository;
import com.taskora.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TareaServiceTest {

    @Mock
    private TareaRepository tareaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TareaUsuarioRepository tareaUsuarioRepository;

    @Mock
    private FaseRepository faseRepository;

    @Mock
    private FaseUsuarioRepository faseUsuarioRepository;

    private TareaService tareaService;
    private Usuario owner;
    private Usuario collaborator;

    @BeforeEach
    void setUp() {
        tareaService = new TareaService(
                tareaRepository,
                usuarioRepository,
                tareaUsuarioRepository,
                faseRepository,
                faseUsuarioRepository);

        owner = buildUser(1L, "Julian Lozano", "julian@taskora.com");
        collaborator = buildUser(2L, "Laura Gomez", "laura@taskora.com");
    }

    @Test
    void createTaskAssignsCreatorAndRegistersOwnerCollaborator() {
        CreateTaskRequest request = new CreateTaskRequest();
        request.setNombre("Implementar endpoints REST");
        request.setDescripcion("Construir controladores y validaciones del backend");
        request.setAsignadoA("Julian Lozano");
        request.setFechaDeEntrega(LocalDate.now().plusDays(3));
        request.setEstado(EstadoTarea.POR_HACER);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(tareaRepository.save(any(Tarea.class))).thenAnswer(inv -> {
            Tarea saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });
        when(tareaRepository.countByTareaPadreId(10L)).thenReturn(0L);
        when(tareaUsuarioRepository.countByIdTareaId(10L)).thenReturn(1L);
        when(faseRepository.countByTareaId(10L)).thenReturn(0L);

        TaskResponse response = tareaService.createTask(request, 1L);

        assertEquals(10L, response.id());
        assertEquals(1L, response.creadorId());
        assertTrue(response.esPropietario());

        ArgumentCaptor<TareaUsuario> captor = ArgumentCaptor.forClass(TareaUsuario.class);
        verify(tareaUsuarioRepository).save(captor.capture());
        assertEquals(RolTarea.PROPIETARIO, captor.getValue().getRol());
        assertEquals(1L, captor.getValue().getUsuario().getId());
    }

    @Test
    void updateTaskRejectsSelfParentAndUnauthorizedUser() {
        Tarea existing = buildTask(10L, owner);
        when(tareaRepository.findById(10L)).thenReturn(Optional.of(existing));

        UpdateTaskRequest request = new UpdateTaskRequest();
        request.setNombre("Actualizar tarea principal");
        request.setDescripcion("Descripcion valida de al menos dieciseis caracteres");
        request.setAsignadoA("Julian Lozano");
        request.setFechaDeEntrega(LocalDate.now().plusDays(2));
        request.setEstado(EstadoTarea.EN_PROCESO);
        request.setTareaPadreId(10L);

        assertThrows(BusinessRuleException.class, () -> tareaService.updateTask(10L, request, 1L));

        when(tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(10L, 99L)).thenReturn(false);
        assertThrows(ForbiddenOperationException.class, () -> tareaService.updateTask(10L, request, 99L));
    }

    @Test
    void deleteTaskAllowsOwnerAndRejectsCollaborator() {
        Tarea existing = buildTask(10L, owner);
        when(tareaRepository.findById(10L)).thenReturn(Optional.of(existing));

        assertThrows(ForbiddenOperationException.class, () -> tareaService.deleteTask(10L, 2L));

        tareaService.deleteTask(10L, 1L);
        verify(tareaRepository).delete(existing);
    }

    @Test
    void addCollaboratorValidatesLimitDuplicatesAndSupportsEmailLookup() {
        Tarea existing = buildTask(10L, owner);
        when(tareaRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(usuarioRepository.findByEmailIgnoreCase("laura@taskora.com")).thenReturn(Optional.of(collaborator));
        when(tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(10L, 2L)).thenReturn(false);
        when(tareaUsuarioRepository.countByIdTareaId(10L)).thenReturn(1L);
        when(tareaUsuarioRepository.save(any(TareaUsuario.class))).thenAnswer(inv -> inv.getArgument(0));

        AddCollaboratorRequest request = new AddCollaboratorRequest();
        request.setEmail("laura@taskora.com");

        CollaboratorResponse added = tareaService.addCollaborator(10L, request, 1L);
        assertEquals(2L, added.usuarioId());
        assertEquals(RolTarea.COLABORADOR, added.rol());

        when(tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(10L, 2L)).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> tareaService.addCollaborator(10L, request, 1L));

        when(tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(10L, 2L)).thenReturn(false);
        when(tareaUsuarioRepository.countByIdTareaId(10L))
                .thenReturn((long) TareaService.MAX_USUARIOS_POR_TAREA);
        assertThrows(BusinessRuleException.class, () -> tareaService.addCollaborator(10L, request, 1L));
    }

    @Test
    void createPhaseAutoAssignsNextNumberAndEnforcesMaxLimit() {
        Tarea existing = buildTask(10L, owner);
        when(tareaRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(faseRepository.countByTareaId(10L)).thenReturn(1L);

        Fase firstPhase = new Fase();
        firstPhase.setId(5L);
        firstPhase.setNumeroFase(1);
        firstPhase.setTarea(existing);
        when(faseRepository.findByTareaIdOrderByNumeroFaseAsc(10L)).thenReturn(List.of(firstPhase));
        when(faseRepository.save(any(Fase.class))).thenAnswer(inv -> {
            Fase saved = inv.getArgument(0);
            saved.setId(6L);
            return saved;
        });

        CreatePhaseRequest request = new CreatePhaseRequest();
        request.setNombre("Pruebas de integración");
        request.setDescripcion("Verificar endpoints protegidos");

        PhaseResponse created = tareaService.createPhase(10L, request, 1L);
        assertEquals(2, created.numeroFase());
        assertEquals("Pruebas de integración", created.nombre());

        when(faseRepository.countByTareaId(10L)).thenReturn((long) TareaService.MAX_FASES_POR_TAREA);
        assertThrows(BusinessRuleException.class, () -> tareaService.createPhase(10L, request, 1L));
    }

    @Test
    void assignUserToPhaseRequiresTaskCollaboration() {
        Tarea existing = buildTask(10L, owner);
        Fase phase = new Fase();
        phase.setId(20L);
        phase.setTarea(existing);
        phase.setNumeroFase(1);
        phase.setNombre("Diseño");

        when(tareaRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(faseRepository.findByIdAndTareaId(20L, 10L)).thenReturn(Optional.of(phase));
        when(tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(10L, 99L)).thenReturn(false);

        assertThrows(BusinessRuleException.class, () -> tareaService.assignUserToPhase(10L, 20L, 99L, 1L));

        when(tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(10L, 2L)).thenReturn(true);
        when(faseUsuarioRepository.existsByIdFaseIdAndIdUsuarioId(20L, 2L)).thenReturn(false);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(collaborator));
        when(faseUsuarioRepository.save(any(FaseUsuario.class))).thenAnswer(inv -> inv.getArgument(0));

        PhaseAssigneeResponse assignee = tareaService.assignUserToPhase(10L, 20L, 2L, 1L);
        assertEquals(2L, assignee.usuarioId());
        assertEquals("laura@taskora.com", assignee.email());
    }

    private Usuario buildUser(Long id, String nombre, String email) {
        Usuario user = new Usuario();
        user.setId(id);
        user.setNombre(nombre);
        user.setEmail(email);
        user.setPasswordHash("encoded-hash");
        user.setActivo(true);
        return user;
    }

    private Tarea buildTask(Long id, Usuario creador) {
        Tarea tarea = new Tarea();
        tarea.setId(id);
        tarea.setCreador(creador);
        tarea.setNombre("Tarea de prueba valida");
        tarea.setDescripcion("Descripcion suficientemente larga para pasar validacion");
        tarea.setAsignadoA("Julian Lozano");
        tarea.setFechaDeEntrega(LocalDate.now().plusDays(4));
        tarea.setEstado(EstadoTarea.POR_HACER);
        return tarea;
    }
}
