package com.taskora.repository;

import com.taskora.model.FaseUsuario;
import com.taskora.model.FaseUsuarioId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaseUsuarioRepository extends JpaRepository<FaseUsuario, FaseUsuarioId> {
    List<FaseUsuario> findByIdFaseId(Long faseId);
    Optional<FaseUsuario> findByIdFaseIdAndIdUsuarioId(Long faseId, Long usuarioId);
    boolean existsByIdFaseIdAndIdUsuarioId(Long faseId, Long usuarioId);
    void deleteByIdFaseIdAndIdUsuarioId(Long faseId, Long usuarioId);
    void deleteByFaseTareaIdAndIdUsuarioId(Long tareaId, Long usuarioId);
}
