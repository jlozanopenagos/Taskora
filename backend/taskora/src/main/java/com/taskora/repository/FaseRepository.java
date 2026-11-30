package com.taskora.repository;

import com.taskora.model.Fase;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaseRepository extends JpaRepository<Fase, Long> {
    long countByTareaId(Long tareaId);
    List<Fase> findByTareaIdOrderByNumeroFaseAsc(Long tareaId);
    boolean existsByTareaIdAndNumeroFase(Long tareaId, Integer numeroFase);
    boolean existsByTareaIdAndNumeroFaseAndIdNot(Long tareaId, Integer numeroFase, Long id);
    Optional<Fase> findByIdAndTareaId(Long id, Long tareaId);
}
