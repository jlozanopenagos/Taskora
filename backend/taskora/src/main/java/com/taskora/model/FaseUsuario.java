package com.taskora.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "fase_usuarios")
public class FaseUsuario {

    @EmbeddedId
    private FaseUsuarioId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("faseId")
    @JoinColumn(name = "fase_id")
    private Fase fase;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("usuarioId")
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "completado_por_usuario", nullable = false)
    private boolean completadoPorUsuario = false;

    @Column(name = "asignado_en", nullable = false, updatable = false)
    private LocalDateTime asignadoEn;

    public FaseUsuario() {
    }

    public FaseUsuario(Fase fase, Usuario usuario) {
        this.fase = fase;
        this.usuario = usuario;
        this.id = new FaseUsuarioId(fase.getId(), usuario.getId());
    }

    @PrePersist
    protected void onCreate() {
        if (this.asignadoEn == null) {
            this.asignadoEn = LocalDateTime.now();
        }
    }

    public FaseUsuarioId getId() {
        return id;
    }

    public void setId(FaseUsuarioId id) {
        this.id = id;
    }

    public Fase getFase() {
        return fase;
    }

    public void setFase(Fase fase) {
        this.fase = fase;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public boolean isCompletadoPorUsuario() {
        return completadoPorUsuario;
    }

    public void setCompletadoPorUsuario(boolean completadoPorUsuario) {
        this.completadoPorUsuario = completadoPorUsuario;
    }

    public LocalDateTime getAsignadoEn() {
        return asignadoEn;
    }
}
