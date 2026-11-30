package com.taskora.dto;

import com.taskora.model.EstadoTarea;
import com.taskora.model.Tarea;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TaskResponse(
        Long id,
        String nombre,
        String descripcion,
        String asignadoA,
        LocalDate fechaDeEntrega,
        EstadoTarea estado,
        Long creadorId,
        String creadorNombre,
        Long tareaPadreId,
        long subtareasCount,
        long colaboradoresCount,
        long fasesCount,
        boolean esPropietario,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn) {

    public static TaskResponse of(
            Tarea tarea,
            long subtareasCount,
            long colaboradoresCount,
            long fasesCount,
            boolean esPropietario) {
        return new TaskResponse(
                tarea.getId(),
                tarea.getNombre(),
                tarea.getDescripcion(),
                tarea.getAsignadoA(),
                tarea.getFechaDeEntrega(),
                tarea.getEstado(),
                tarea.getCreador() != null ? tarea.getCreador().getId() : null,
                tarea.getCreador() != null ? tarea.getCreador().getNombre() : null,
                tarea.getTareaPadre() != null ? tarea.getTareaPadre().getId() : null,
                subtareasCount,
                colaboradoresCount,
                fasesCount,
                esPropietario,
                tarea.getCreadoEn(),
                tarea.getActualizadoEn());
    }
}
