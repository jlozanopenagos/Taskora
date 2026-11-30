package com.taskora.dto;

import jakarta.validation.constraints.NotNull;

public class UpdatePhaseAssignmentRequest {

    @NotNull(message = "Debes indicar si la fase fue completada.")
    private Boolean completadoPorUsuario;

    public Boolean getCompletadoPorUsuario() {
        return completadoPorUsuario;
    }

    public void setCompletadoPorUsuario(Boolean completadoPorUsuario) {
        this.completadoPorUsuario = completadoPorUsuario;
    }
}
