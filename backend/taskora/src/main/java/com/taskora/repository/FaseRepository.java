package com.taskora.repository;

import com.taskora.model.Fase;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaseRepository extends JpaRepository<Fase, Long> {
    long countByTareaId(Long tareaId);
    List<Fase> findByTareaIdOrderByNumeroFaseAsc(Long tareaId);
}
