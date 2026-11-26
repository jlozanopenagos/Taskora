package com.taskora.repository;

import com.taskora.model.EstadoTarea;
import com.taskora.model.Tarea;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TareaRepository extends JpaRepository<Tarea, Long> {
    List<Tarea> findByEstado(EstadoTarea estado);
    List<Tarea> findByTareaPadreId(Long tareaPadreId);
}
