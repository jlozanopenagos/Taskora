package com.taskora.dto;

import jakarta.validation.constraints.NotNull;

public class AssignPhaseUserRequest {

    @NotNull(message = "Debes seleccionar un usuario.")
    private Long usuarioId;

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }
}
