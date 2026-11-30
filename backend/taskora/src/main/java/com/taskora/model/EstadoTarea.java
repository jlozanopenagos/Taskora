package com.taskora.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum EstadoTarea {
    POR_HACER("POR HACER"),
    EN_PROCESO("EN PROCESO"),
    REVISION("REVISIÓN"),
    HECHO("HECHO");

    private final String valor;

    EstadoTarea(String valor) {
        this.valor = valor;
    }

    @JsonValue
    public String getValor() {
        return valor;
    }

    @JsonCreator
    public static EstadoTarea fromValor(String texto) {
        if (texto == null) {
            return null;
        }
        // Acepta tanto el texto legible ("POR HACER") como el nombre del enum ("POR_HACER")
        String normalizado = texto.trim();
        for (EstadoTarea estado : values()) {
            if (estado.valor.equalsIgnoreCase(normalizado) || estado.name().equalsIgnoreCase(normalizado)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("Estado inválido: " + texto);
    }
}
