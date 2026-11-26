package com.taskora.repository;

import com.taskora.model.FaseUsuario;
import com.taskora.model.FaseUsuarioId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaseUsuarioRepository extends JpaRepository<FaseUsuario, FaseUsuarioId> {
}
