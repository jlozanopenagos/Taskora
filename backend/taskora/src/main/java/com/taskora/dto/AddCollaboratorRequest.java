package com.taskora.dto;

import com.taskora.model.RolTarea;

public class AddCollaboratorRequest {

    private Long usuarioId;
    private String email;
    private RolTarea rol = RolTarea.COLABORADOR;

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public RolTarea getRol() {
        return rol;
    }

    public void setRol(RolTarea rol) {
        this.rol = rol;
    }
}
