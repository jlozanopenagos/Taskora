package com.taskora.dto;

import com.taskora.model.Usuario;

public record UserSummary(Long id, String nombre, String email) {

    public static UserSummary from(Usuario usuario) {
        return new UserSummary(usuario.getId(), usuario.getNombre(), usuario.getEmail());
    }
}
