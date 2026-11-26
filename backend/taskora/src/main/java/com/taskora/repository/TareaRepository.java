package com.taskora.repository;

import com.taskora.model.EstadoTarea;
import com.taskora.model.Tarea;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    long countByTareaPadreId(Long tareaPadreId);

    @Query("""
            SELECT DISTINCT t
            FROM Tarea t
            LEFT JOIN t.colaboradores c
            WHERE (t.creador.id = :usuarioId OR c.usuario.id = :usuarioId)
              AND (:estado IS NULL OR t.estado = :estado)
              AND (:search IS NULL OR LOWER(t.nombre) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY t.creadoEn DESC
            """)
    List<Tarea> findAccessibleTasks(
            @Param("usuarioId") Long usuarioId,
            @Param("estado") EstadoTarea estado,
            @Param("search") String search);
}
