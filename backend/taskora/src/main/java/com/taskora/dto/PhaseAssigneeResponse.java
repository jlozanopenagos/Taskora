package com.taskora.dto;

import com.taskora.model.FaseUsuario;
import java.time.LocalDateTime;

public record PhaseAssigneeResponse(
        Long usuarioId,
        String nombre,
        String email,
        boolean completadoPorUsuario,
        LocalDateTime asignadoEn) {

    public static PhaseAssigneeResponse from(FaseUsuario faseUsuario) {
        return new PhaseAssigneeResponse(
                faseUsuario.getUsuario().getId(),
                faseUsuario.getUsuario().getNombre(),
                faseUsuario.getUsuario().getEmail(),
                faseUsuario.isCompletadoPorUsuario(),
                faseUsuario.getAsignadoEn());
    }
}
