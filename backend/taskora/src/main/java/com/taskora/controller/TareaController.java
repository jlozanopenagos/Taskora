package com.taskora.controller;

import com.taskora.dto.AddCollaboratorRequest;
import com.taskora.dto.AssignPhaseUserRequest;
import com.taskora.dto.CollaboratorResponse;
import com.taskora.dto.CreatePhaseRequest;
import com.taskora.dto.CreateTaskRequest;
import com.taskora.dto.PhaseAssigneeResponse;
import com.taskora.dto.PhaseResponse;
import com.taskora.dto.TaskResponse;
import com.taskora.dto.UpdatePhaseAssignmentRequest;
import com.taskora.dto.UpdatePhaseRequest;
import com.taskora.dto.UpdateTaskRequest;
import com.taskora.dto.UpdateTaskStatusRequest;
import com.taskora.model.EstadoTarea;
import com.taskora.security.TaskoraUserPrincipal;
import com.taskora.service.TareaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST protegida para tareas, subtareas, colaboradores y fases del usuario autenticado.
 */
@RestController
@RequestMapping("/api/tasks")
public class TareaController {

    private final TareaService tareaService;

    public TareaController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> listTasks(
            @AuthenticationPrincipal TaskoraUserPrincipal principal,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String search) {
        EstadoTarea parsedEstado = (estado == null || estado.isBlank()) ? null : EstadoTarea.fromValor(estado);
        return ResponseEntity.ok(tareaService.listTasks(principal.getId(), parsedEstado, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getTaskById(
            @PathVariable Long id,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.ok(tareaService.getTaskById(id, principal.getId()));
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody CreateTaskRequest request,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tareaService.createTask(request, principal.getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.ok(tareaService.updateTask(id, request, principal.getId()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TaskResponse> updateTaskStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskStatusRequest request,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.ok(tareaService.updateTaskStatus(id, request.getEstado(), principal.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        tareaService.deleteTask(id, principal.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/subtasks")
    public ResponseEntity<List<TaskResponse>> listSubtasks(
            @PathVariable Long id,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.ok(tareaService.listSubtasks(id, principal.getId()));
    }

    @GetMapping("/{id}/collaborators")
    public ResponseEntity<List<CollaboratorResponse>> listCollaborators(
            @PathVariable Long id,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.ok(tareaService.listCollaborators(id, principal.getId()));
    }

    @PostMapping("/{id}/collaborators")
    public ResponseEntity<CollaboratorResponse> addCollaborator(
            @PathVariable Long id,
            @Valid @RequestBody AddCollaboratorRequest request,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tareaService.addCollaborator(id, request, principal.getId()));
    }

    @DeleteMapping("/{id}/collaborators/{usuarioId}")
    public ResponseEntity<Void> removeCollaborator(
            @PathVariable Long id,
            @PathVariable Long usuarioId,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        tareaService.removeCollaborator(id, usuarioId, principal.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/phases")
    public ResponseEntity<List<PhaseResponse>> listPhases(
            @PathVariable Long id,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.ok(tareaService.listPhases(id, principal.getId()));
    }

    @PostMapping("/{id}/phases")
    public ResponseEntity<PhaseResponse> createPhase(
            @PathVariable Long id,
            @Valid @RequestBody CreatePhaseRequest request,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tareaService.createPhase(id, request, principal.getId()));
    }

    @PutMapping("/{id}/phases/{phaseId}")
    public ResponseEntity<PhaseResponse> updatePhase(
            @PathVariable Long id,
            @PathVariable Long phaseId,
            @Valid @RequestBody UpdatePhaseRequest request,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.ok(tareaService.updatePhase(id, phaseId, request, principal.getId()));
    }

    @DeleteMapping("/{id}/phases/{phaseId}")
    public ResponseEntity<Void> deletePhase(
            @PathVariable Long id,
            @PathVariable Long phaseId,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        tareaService.deletePhase(id, phaseId, principal.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/phases/{phaseId}/assignees")
    public ResponseEntity<PhaseAssigneeResponse> assignUserToPhase(
            @PathVariable Long id,
            @PathVariable Long phaseId,
            @Valid @RequestBody AssignPhaseUserRequest request,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tareaService.assignUserToPhase(id, phaseId, request.getUsuarioId(), principal.getId()));
    }

    @PatchMapping("/{id}/phases/{phaseId}/assignees/{usuarioId}")
    public ResponseEntity<PhaseAssigneeResponse> updatePhaseAssignment(
            @PathVariable Long id,
            @PathVariable Long phaseId,
            @PathVariable Long usuarioId,
            @Valid @RequestBody UpdatePhaseAssignmentRequest request,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        return ResponseEntity.ok(
                tareaService.updatePhaseAssignment(
                        id, phaseId, usuarioId, request.getCompletadoPorUsuario(), principal.getId()));
    }

    @DeleteMapping("/{id}/phases/{phaseId}/assignees/{usuarioId}")
    public ResponseEntity<Void> removeUserFromPhase(
            @PathVariable Long id,
            @PathVariable Long phaseId,
            @PathVariable Long usuarioId,
            @AuthenticationPrincipal TaskoraUserPrincipal principal) {
        tareaService.removeUserFromPhase(id, phaseId, usuarioId, principal.getId());
        return ResponseEntity.noContent().build();
    }
}
