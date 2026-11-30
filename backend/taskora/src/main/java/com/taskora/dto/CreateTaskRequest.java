package com.taskora.dto;

import com.taskora.model.EstadoTarea;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class CreateTaskRequest {

    @NotBlank(message = "El nombre no puede estar en blanco.")
    @Size(min = 9, max = 150, message = "El nombre debe tener más de 8 caracteres.")
    private String nombre;

    @NotBlank(message = "La descripción no puede estar en blanco.")
    @Size(min = 16, message = "La descripción debe tener más de 15 caracteres.")
    private String descripcion;

    @NotBlank(message = "El asignado a no puede estar en blanco.")
    @Size(min = 9, max = 100, message = "El asignado a debe tener más de 8 caracteres.")
    private String asignadoA;

    @NotNull(message = "Debes seleccionar una fecha de entrega.")
    @FutureOrPresent(message = "La fecha de entrega no puede ser anterior a hoy.")
    private LocalDate fechaDeEntrega;

    @NotNull(message = "Debes seleccionar un estado válido.")
    private EstadoTarea estado = EstadoTarea.POR_HACER;

    private Long tareaPadreId;

    public Long getTareaPadreId() {
        return tareaPadreId;
    }

    public void setTareaPadreId(Long tareaPadreId) {
        this.tareaPadreId = tareaPadreId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getAsignadoA() {
        return asignadoA;
    }

    public void setAsignadoA(String asignadoA) {
        this.asignadoA = asignadoA;
    }

    public LocalDate getFechaDeEntrega() {
        return fechaDeEntrega;
    }

    public void setFechaDeEntrega(LocalDate fechaDeEntrega) {
        this.fechaDeEntrega = fechaDeEntrega;
    }

    public EstadoTarea getEstado() {
        return estado;
    }

    public void setEstado(EstadoTarea estado) {
        this.estado = estado;
    }
}
