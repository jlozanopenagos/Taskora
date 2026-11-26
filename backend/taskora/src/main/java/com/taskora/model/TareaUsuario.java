package com.taskora.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "tarea_usuarios")
public class TareaUsuario {

    @EmbeddedId
    private TareaUsuarioId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("tareaId")
    @JoinColumn(name = "tarea_id")
    private Tarea tarea;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("usuarioId")
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RolTarea rol = RolTarea.COLABORADOR;

    @Column(name = "unido_en", nullable = false, updatable = false)
    private LocalDateTime unidoEn;

    public TareaUsuario() {
    }

    public TareaUsuario(Tarea tarea, Usuario usuario, RolTarea rol) {
        this.tarea = tarea;
        this.usuario = usuario;
        this.rol = rol != null ? rol : RolTarea.COLABORADOR;
        this.id = new TareaUsuarioId(tarea.getId(), usuario.getId());
    }

    @PrePersist
    protected void onCreate() {
        if (this.unidoEn == null) {
            this.unidoEn = LocalDateTime.now();
        }
    }

    public TareaUsuarioId getId() {
        return id;
    }

    public void setId(TareaUsuarioId id) {
        this.id = id;
    }

    public Tarea getTarea() {
        return tarea;
    }

    public void setTarea(Tarea tarea) {
        this.tarea = tarea;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public RolTarea getRol() {
        return rol;
    }

    public void setRol(RolTarea rol) {
        this.rol = rol;
    }

    public LocalDateTime getUnidoEn() {
        return unidoEn;
    }
}
