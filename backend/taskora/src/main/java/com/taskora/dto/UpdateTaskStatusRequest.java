package com.taskora.dto;

import com.taskora.model.EstadoTarea;
import jakarta.validation.constraints.NotNull;

public class UpdateTaskStatusRequest {

    @NotNull(message = "Debes seleccionar un estado válido.")
    private EstadoTarea estado;

    public EstadoTarea getEstado() {
        return estado;
    }

    public void setEstado(EstadoTarea estado) {
        this.estado = estado;
    }
}
