package com.taskora.dto;

import com.taskora.model.RolTarea;
import com.taskora.model.TareaUsuario;
import java.time.LocalDateTime;

public record CollaboratorResponse(
        Long usuarioId,
        String nombre,
        String email,
        RolTarea rol,
        LocalDateTime unidoEn) {

    public static CollaboratorResponse from(TareaUsuario tareaUsuario) {
        return new CollaboratorResponse(
                tareaUsuario.getUsuario().getId(),
                tareaUsuario.getUsuario().getNombre(),
                tareaUsuario.getUsuario().getEmail(),
                tareaUsuario.getRol(),
                tareaUsuario.getUnidoEn());
    }
}
