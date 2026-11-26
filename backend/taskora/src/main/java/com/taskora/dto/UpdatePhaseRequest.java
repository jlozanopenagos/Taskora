package com.taskora.dto;

import com.taskora.model.EstadoTarea;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class UpdatePhaseRequest {

    @Min(value = 1, message = "El número de fase debe estar entre 1 y 25.")
    @Max(value = 25, message = "Una tarea no puede tener más de 25 fases.")
    private Integer numeroFase;

    @NotBlank(message = "El nombre de la fase es obligatorio.")
    @Size(max = 150, message = "El nombre de la fase no puede superar los 150 caracteres.")
    private String nombre;

    private String descripcion;

    @NotNull(message = "Debes seleccionar un estado válido.")
    private EstadoTarea estado;

    private LocalDate fechaDeEntrega;

    public Integer getNumeroFase() {
        return numeroFase;
    }

    public void setNumeroFase(Integer numeroFase) {
        this.numeroFase = numeroFase;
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

    public EstadoTarea getEstado() {
        return estado;
    }

    public void setEstado(EstadoTarea estado) {
        this.estado = estado;
    }

    public LocalDate getFechaDeEntrega() {
        return fechaDeEntrega;
    }

    public void setFechaDeEntrega(LocalDate fechaDeEntrega) {
        this.fechaDeEntrega = fechaDeEntrega;
    }
}
