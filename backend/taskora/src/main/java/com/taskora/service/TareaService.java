package com.taskora.service;

import com.taskora.dto.AddCollaboratorRequest;
import com.taskora.dto.CollaboratorResponse;
import com.taskora.dto.CreatePhaseRequest;
import com.taskora.dto.CreateTaskRequest;
import com.taskora.dto.PhaseAssigneeResponse;
import com.taskora.dto.PhaseResponse;
import com.taskora.dto.TaskResponse;
import com.taskora.dto.UpdatePhaseRequest;
import com.taskora.dto.UpdateTaskRequest;
import com.taskora.exception.BusinessRuleException;
import com.taskora.exception.DuplicateResourceException;
import com.taskora.exception.ForbiddenOperationException;
import com.taskora.exception.ResourceNotFoundException;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TareaService {

    public static final int MAX_USUARIOS_POR_TAREA = 10;
    public static final int MAX_FASES_POR_TAREA = 25;

    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;
    private final TareaUsuarioRepository tareaUsuarioRepository;
    private final FaseRepository faseRepository;
    private final FaseUsuarioRepository faseUsuarioRepository;

    public TareaService(
            TareaRepository tareaRepository,
            UsuarioRepository usuarioRepository,
            TareaUsuarioRepository tareaUsuarioRepository,
            FaseRepository faseRepository,
            FaseUsuarioRepository faseUsuarioRepository) {
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
        this.tareaUsuarioRepository = tareaUsuarioRepository;
        this.faseRepository = faseRepository;
        this.faseUsuarioRepository = faseUsuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(Long usuarioId, EstadoTarea estado, String search) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        return tareaRepository.findAccessibleTasks(usuarioId, estado, cleanSearch)
                .stream()
                .map(tarea -> toTaskResponse(tarea, usuarioId))
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long tareaId, Long usuarioId) {
        Tarea tarea = getAccessibleTaskEntity(tareaId, usuarioId);
        return toTaskResponse(tarea, usuarioId);
    }

    @Transactional
    public TaskResponse createTask(CreateTaskRequest request, Long usuarioId) {
        Usuario creador = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el usuario autenticado."));

        Tarea tarea = new Tarea();
        tarea.setNombre(request.getNombre().trim());
        tarea.setDescripcion(request.getDescripcion().trim());
        tarea.setAsignadoA(request.getAsignadoA().trim());
        tarea.setFechaDeEntrega(request.getFechaDeEntrega());
        tarea.setEstado(request.getEstado() != null ? request.getEstado() : EstadoTarea.POR_HACER);
        tarea.setCreador(creador);

        if (request.getTareaPadreId() != null) {
            Tarea padre = getAccessibleTaskEntity(request.getTareaPadreId(), usuarioId);
            tarea.setTareaPadre(padre);
        }

        Tarea saved = tareaRepository.save(tarea);
        // El creador siempre queda registrado en tarea_usuarios como PROPIETARIO
        tareaUsuarioRepository.save(new TareaUsuario(saved, creador, RolTarea.PROPIETARIO));
        return toTaskResponse(saved, usuarioId);
    }

    @Transactional
    public TaskResponse updateTask(Long tareaId, UpdateTaskRequest request, Long usuarioId) {
        Tarea existente = getAccessibleTaskEntity(tareaId, usuarioId);

        if (request.getTareaPadreId() != null) {
            if (tareaId.equals(request.getTareaPadreId())) {
                throw new BusinessRuleException("Una tarea no puede ser subtarea de sí misma.");
            }
            Tarea padre = getAccessibleTaskEntity(request.getTareaPadreId(), usuarioId);
            validateNoSubtaskCycle(tareaId, padre);
            existente.setTareaPadre(padre);
        }

        existente.setNombre(request.getNombre().trim());
        existente.setDescripcion(request.getDescripcion().trim());
        existente.setAsignadoA(request.getAsignadoA().trim());
        existente.setFechaDeEntrega(request.getFechaDeEntrega());
        existente.setEstado(request.getEstado());

        Tarea saved = tareaRepository.save(existente);
        return toTaskResponse(saved, usuarioId);
    }

    @Transactional
    public TaskResponse updateTaskStatus(Long tareaId, EstadoTarea estado, Long usuarioId) {
        Tarea existente = getAccessibleTaskEntity(tareaId, usuarioId);
        if (estado == null) {
            throw new BusinessRuleException("Debes seleccionar un estado válido.");
        }
        existente.setEstado(estado);
        Tarea saved = tareaRepository.save(existente);
        return toTaskResponse(saved, usuarioId);
    }

    @Transactional
    public void deleteTask(Long tareaId, Long usuarioId) {
        Tarea existente = getOwnedTaskEntity(tareaId, usuarioId);
        tareaRepository.delete(existente);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listSubtasks(Long tareaId, Long usuarioId) {
        getAccessibleTaskEntity(tareaId, usuarioId);
        return tareaRepository.findByTareaPadreId(tareaId)
                .stream()
                .map(subtask -> toTaskResponse(subtask, usuarioId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CollaboratorResponse> listCollaborators(Long tareaId, Long usuarioId) {
        getAccessibleTaskEntity(tareaId, usuarioId);
        return tareaUsuarioRepository.findByIdTareaId(tareaId)
                .stream()
                .map(CollaboratorResponse::from)
                .toList();
    }

    @Transactional
    public CollaboratorResponse addCollaborator(Long tareaId, AddCollaboratorRequest request, Long usuarioId) {
        Tarea tarea = getOwnedTaskEntity(tareaId, usuarioId);

        if (request.getRol() == RolTarea.PROPIETARIO) {
            throw new BusinessRuleException("Solo el creador puede tener el rol de propietario.");
        }

        Usuario target = resolveTargetUser(request);
        if (!target.isActivo()) {
            throw new BusinessRuleException("El usuario seleccionado no está activo.");
        }

        if (tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(tareaId, target.getId())) {
            throw new DuplicateResourceException("El usuario ya está asignado a esta tarea.");
        }

        if (tareaUsuarioRepository.countByIdTareaId(tareaId) >= MAX_USUARIOS_POR_TAREA) {
            throw new BusinessRuleException(
                    "Una tarea no puede tener más de " + MAX_USUARIOS_POR_TAREA + " usuarios asignados.");
        }

        TareaUsuario saved = tareaUsuarioRepository.save(new TareaUsuario(tarea, target, RolTarea.COLABORADOR));
        return CollaboratorResponse.from(saved);
    }

    @Transactional
    public void removeCollaborator(Long tareaId, Long collaboratorUserId, Long usuarioId) {
        Tarea tarea = getOwnedTaskEntity(tareaId, usuarioId);

        if (isOwner(tarea, collaboratorUserId)) {
            throw new BusinessRuleException("No puedes eliminar al propietario de la tarea.");
        }

        if (!tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(tareaId, collaboratorUserId)) {
            throw new ResourceNotFoundException("El usuario no es colaborador de esta tarea.");
        }

        // Al quitar un colaborador de la tarea, se limpian sus asignaciones en fases de esa tarea
        faseUsuarioRepository.deleteByFaseTareaIdAndIdUsuarioId(tareaId, collaboratorUserId);
        tareaUsuarioRepository.deleteByIdTareaIdAndIdUsuarioId(tareaId, collaboratorUserId);
    }

    @Transactional(readOnly = true)
    public List<PhaseResponse> listPhases(Long tareaId, Long usuarioId) {
        getAccessibleTaskEntity(tareaId, usuarioId);
        return faseRepository.findByTareaIdOrderByNumeroFaseAsc(tareaId)
                .stream()
                .map(fase -> PhaseResponse.of(fase, faseUsuarioRepository.findByIdFaseId(fase.getId())))
                .toList();
    }

    @Transactional
    public PhaseResponse createPhase(Long tareaId, CreatePhaseRequest request, Long usuarioId) {
        Tarea tarea = getAccessibleTaskEntity(tareaId, usuarioId);

        if (faseRepository.countByTareaId(tareaId) >= MAX_FASES_POR_TAREA) {
            throw new BusinessRuleException("Una tarea no puede tener más de " + MAX_FASES_POR_TAREA + " fases.");
        }

        Integer numeroFase = resolvePhaseNumber(tareaId, request.getNumeroFase());

        Fase fase = new Fase();
        fase.setTarea(tarea);
        fase.setNumeroFase(numeroFase);
        fase.setNombre(request.getNombre().trim());
        fase.setDescripcion(request.getDescripcion() != null ? request.getDescripcion().trim() : null);
        fase.setEstado(request.getEstado() != null ? request.getEstado() : EstadoTarea.POR_HACER);
        fase.setFechaDeEntrega(request.getFechaDeEntrega());

        Fase saved = faseRepository.save(fase);
        return PhaseResponse.of(saved, List.of());
    }

    @Transactional
    public PhaseResponse updatePhase(Long tareaId, Long faseId, UpdatePhaseRequest request, Long usuarioId) {
        getAccessibleTaskEntity(tareaId, usuarioId);
        Fase fase = getPhaseEntity(tareaId, faseId);

        if (request.getNumeroFase() != null) {
            validatePhaseNumberRange(request.getNumeroFase());
            if (!request.getNumeroFase().equals(fase.getNumeroFase())
                    && faseRepository.existsByTareaIdAndNumeroFaseAndIdNot(tareaId, request.getNumeroFase(), faseId)) {
                throw new DuplicateResourceException(
                        "Ya existe una fase con el número " + request.getNumeroFase() + " en esta tarea.");
            }
            fase.setNumeroFase(request.getNumeroFase());
        }

        fase.setNombre(request.getNombre().trim());
        fase.setDescripcion(request.getDescripcion() != null ? request.getDescripcion().trim() : null);
        fase.setEstado(request.getEstado());
        fase.setFechaDeEntrega(request.getFechaDeEntrega());

        Fase saved = faseRepository.save(fase);
        return PhaseResponse.of(saved, faseUsuarioRepository.findByIdFaseId(saved.getId()));
    }

    @Transactional
    public void deletePhase(Long tareaId, Long faseId, Long usuarioId) {
        getAccessibleTaskEntity(tareaId, usuarioId);
        Fase fase = getPhaseEntity(tareaId, faseId);
        faseRepository.delete(fase);
    }

    @Transactional
    public PhaseAssigneeResponse assignUserToPhase(
            Long tareaId, Long faseId, Long targetUserId, Long usuarioId) {
        getAccessibleTaskEntity(tareaId, usuarioId);
        Fase fase = getPhaseEntity(tareaId, faseId);

        if (!tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(tareaId, targetUserId)) {
            throw new BusinessRuleException("Solo los colaboradores de la tarea pueden asignarse a sus fases.");
        }

        if (faseUsuarioRepository.existsByIdFaseIdAndIdUsuarioId(faseId, targetUserId)) {
            throw new DuplicateResourceException("El usuario ya está asignado a esta fase.");
        }

        Usuario target = usuarioRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el usuario con id: " + targetUserId));

        FaseUsuario saved = faseUsuarioRepository.save(new FaseUsuario(fase, target));
        return PhaseAssigneeResponse.from(saved);
    }

    @Transactional
    public PhaseAssigneeResponse updatePhaseAssignment(
            Long tareaId, Long faseId, Long targetUserId, boolean completado, Long usuarioId) {
        getAccessibleTaskEntity(tareaId, usuarioId);
        getPhaseEntity(tareaId, faseId);

        FaseUsuario faseUsuario = faseUsuarioRepository.findByIdFaseIdAndIdUsuarioId(faseId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("El usuario no está asignado a esta fase."));
        faseUsuario.setCompletadoPorUsuario(completado);

        FaseUsuario saved = faseUsuarioRepository.save(faseUsuario);
        return PhaseAssigneeResponse.from(saved);
    }

    @Transactional
    public void removeUserFromPhase(Long tareaId, Long faseId, Long targetUserId, Long usuarioId) {
        getAccessibleTaskEntity(tareaId, usuarioId);
        getPhaseEntity(tareaId, faseId);

        if (!faseUsuarioRepository.existsByIdFaseIdAndIdUsuarioId(faseId, targetUserId)) {
            throw new ResourceNotFoundException("El usuario no está asignado a esta fase.");
        }

        faseUsuarioRepository.deleteByIdFaseIdAndIdUsuarioId(faseId, targetUserId);
    }

    private boolean isOwner(Tarea tarea, Long usuarioId) {
        return tarea.getCreador() != null && usuarioId.equals(tarea.getCreador().getId());
    }

    private Tarea getAccessibleTaskEntity(Long tareaId, Long usuarioId) {
        Tarea tarea = tareaRepository.findById(tareaId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la tarea con id: " + tareaId));
        if (!isOwner(tarea, usuarioId) && !tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(tareaId, usuarioId)) {
            throw new ForbiddenOperationException("No tienes permisos para acceder a esta tarea.");
        }
        return tarea;
    }

    private Tarea getOwnedTaskEntity(Long tareaId, Long usuarioId) {
        Tarea tarea = tareaRepository.findById(tareaId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la tarea con id: " + tareaId));
        if (!isOwner(tarea, usuarioId)) {
            throw new ForbiddenOperationException("Solo el propietario de la tarea puede realizar esta acción.");
        }
        return tarea;
    }

    private Fase getPhaseEntity(Long tareaId, Long faseId) {
        return faseRepository.findByIdAndTareaId(faseId, tareaId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la fase con id: " + faseId));
    }

    private void validateNoSubtaskCycle(Long tareaId, Tarea padre) {
        // Sube por la cadena de ancestros para impedir que una tarea quede como ancestro de sí misma
        Tarea cursor = padre;
        while (cursor != null) {
            if (tareaId.equals(cursor.getId())) {
                throw new BusinessRuleException("La jerarquía de subtareas no puede contener ciclos.");
            }
            cursor = cursor.getTareaPadre();
        }
    }

    private Usuario resolveTargetUser(AddCollaboratorRequest request) {
        if (request.getUsuarioId() != null) {
            return usuarioRepository.findById(request.getUsuarioId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "No se encontró el usuario con id: " + request.getUsuarioId()));
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            return usuarioRepository.findByEmailIgnoreCase(request.getEmail().trim())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "No se encontró un usuario con el correo: " + request.getEmail().trim()));
        }
        throw new BusinessRuleException("Debes indicar el usuario o correo electrónico del colaborador.");
    }

    private Integer resolvePhaseNumber(Long tareaId, Integer requestedNumber) {
        if (requestedNumber != null) {
            validatePhaseNumberRange(requestedNumber);
            if (faseRepository.existsByTareaIdAndNumeroFase(tareaId, requestedNumber)) {
                throw new DuplicateResourceException(
                        "Ya existe una fase con el número " + requestedNumber + " en esta tarea.");
            }
            return requestedNumber;
        }

        // Si el cliente omite numeroFase, asigna el primer hueco libre entre 1 y 25
        Set<Integer> usedNumbers = new HashSet<>();
        for (Fase existing : faseRepository.findByTareaIdOrderByNumeroFaseAsc(tareaId)) {
            usedNumbers.add(existing.getNumeroFase());
        }
        for (int candidate = 1; candidate <= MAX_FASES_POR_TAREA; candidate++) {
            if (!usedNumbers.contains(candidate)) {
                return candidate;
            }
        }
        throw new BusinessRuleException("Una tarea no puede tener más de " + MAX_FASES_POR_TAREA + " fases.");
    }

    private void validatePhaseNumberRange(Integer numeroFase) {
        if (numeroFase < 1 || numeroFase > MAX_FASES_POR_TAREA) {
            throw new BusinessRuleException(
                    "El número de fase debe estar entre 1 y " + MAX_FASES_POR_TAREA + ".");
        }
    }

    private TaskResponse toTaskResponse(Tarea tarea, Long usuarioId) {
        long subtareasCount = tareaRepository.countByTareaPadreId(tarea.getId());
        long colaboradoresCount = tareaUsuarioRepository.countByIdTareaId(tarea.getId());
        long fasesCount = faseRepository.countByTareaId(tarea.getId());
        boolean esPropietario = isOwner(tarea, usuarioId);
        return TaskResponse.of(tarea, subtareasCount, colaboradoresCount, fasesCount, esPropietario);
    }
}
