package com.taskora.repository;

import com.taskora.model.EstadoTarea;
import com.taskora.model.Tarea;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TareaRepository extends JpaRepository<Tarea, Long> {
    List<Tarea> findByEstado(EstadoTarea estado);

    List<Tarea> findByNombreContainingIgnoreCase(String nombre);

    List<Tarea> findByEstadoAndNombreContainingIgnoreCase(EstadoTarea estado, String nombre);

    List<Tarea> findByCreadorId(Long creadorId);

    List<Tarea> findByCreadorIdAndEstado(Long creadorId, EstadoTarea estado);

    List<Tarea> findByCreadorIdAndNombreContainingIgnoreCase(Long creadorId, String nombre);

    List<Tarea> findByCreadorIdAndEstadoAndNombreContainingIgnoreCase(
            Long creadorId, EstadoTarea estado, String nombre);

    Optional<Tarea> findByIdAndCreadorId(Long id, Long creadorId);

    List<Tarea> findByTareaPadreId(Long tareaPadreId);
}
