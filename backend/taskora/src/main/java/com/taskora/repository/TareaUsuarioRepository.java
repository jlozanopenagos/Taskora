package com.taskora.repository;

import com.taskora.model.TareaUsuario;
import com.taskora.model.TareaUsuarioId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TareaUsuarioRepository extends JpaRepository<TareaUsuario, TareaUsuarioId> {
    long countByIdTareaId(Long tareaId);
    boolean existsByIdTareaIdAndIdUsuarioId(Long tareaId, Long usuarioId);
    List<TareaUsuario> findByIdTareaId(Long tareaId);
    Optional<TareaUsuario> findByIdTareaIdAndIdUsuarioId(Long tareaId, Long usuarioId);
    void deleteByIdTareaIdAndIdUsuarioId(Long tareaId, Long usuarioId);
}
