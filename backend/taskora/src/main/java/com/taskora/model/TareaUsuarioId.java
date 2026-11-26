package com.taskora.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class TareaUsuarioId implements Serializable {

    @Column(name = "tarea_id")
    private Long tareaId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    public TareaUsuarioId() {
    }

    public TareaUsuarioId(Long tareaId, Long usuarioId) {
        this.tareaId = tareaId;
        this.usuarioId = usuarioId;
    }

    public Long getTareaId() {
        return tareaId;
    }

    public void setTareaId(Long tareaId) {
        this.tareaId = tareaId;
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
        if (!(o instanceof TareaUsuarioId that)) return false;
        return Objects.equals(tareaId, that.tareaId) && Objects.equals(usuarioId, that.usuarioId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tareaId, usuarioId);
    }
}
