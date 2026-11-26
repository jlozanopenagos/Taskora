package com.taskora.dto;

import com.taskora.model.EstadoTarea;
import com.taskora.model.Fase;
import com.taskora.model.FaseUsuario;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PhaseResponse(
        Long id,
        Long tareaId,
        Integer numeroFase,
        String nombre,
        String descripcion,
        EstadoTarea estado,
        LocalDate fechaDeEntrega,
        LocalDateTime creadoEn,
        List<PhaseAssigneeResponse> asignados) {

    public static PhaseResponse of(Fase fase, List<FaseUsuario> asignados) {
        List<PhaseAssigneeResponse> items = asignados == null
                ? List.of()
                : asignados.stream().map(PhaseAssigneeResponse::from).toList();
        return new PhaseResponse(
                fase.getId(),
                fase.getTarea() != null ? fase.getTarea().getId() : null,
                fase.getNumeroFase(),
                fase.getNombre(),
                fase.getDescripcion(),
                fase.getEstado(),
                fase.getFechaDeEntrega(),
                fase.getCreadoEn(),
                items);
    }
}
