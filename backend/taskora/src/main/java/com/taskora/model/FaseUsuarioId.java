package com.taskora.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class FaseUsuarioId implements Serializable {

    @Column(name = "fase_id")
    private Long faseId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    public FaseUsuarioId() {
    }

    public FaseUsuarioId(Long faseId, Long usuarioId) {
        this.faseId = faseId;
        this.usuarioId = usuarioId;
    }

    public Long getFaseId() {
        return faseId;
    }

    public void setFaseId(Long faseId) {
        this.faseId = faseId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FaseUsuarioId that)) return false;
        return Objects.equals(faseId, that.faseId) && Objects.equals(usuarioId, that.usuarioId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(faseId, usuarioId);
    }
}
