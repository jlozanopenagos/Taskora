package com.taskora.service;

import com.taskora.exception.BusinessRuleException;
import com.taskora.exception.ResourceNotFoundException;
import com.taskora.model.Fase;
import com.taskora.model.FaseUsuario;
import com.taskora.model.RolTarea;
import com.taskora.model.Tarea;
import com.taskora.model.TareaUsuario;
import com.taskora.model.TareaUsuarioId;
import com.taskora.model.Usuario;
import com.taskora.repository.FaseRepository;
import com.taskora.repository.FaseUsuarioRepository;
import com.taskora.repository.TareaRepository;
import com.taskora.repository.TareaUsuarioRepository;
import com.taskora.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TareaService {

    public static final int MAX_USUARIOS_POR_TAREA = 10;
    public static final int MAX_FASES_POR_TAREA = 25;

    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;
    private final TareaUsuarioRepository tareaUsuarioRepository;
    private final FaseRepository faseRepository;
    private final FaseUsuarioRepository faseUsuarioRepository;

    public TareaService(
            TareaRepository tareaRepository,
            UsuarioRepository usuarioRepository,
            TareaUsuarioRepository tareaUsuarioRepository,
            FaseRepository faseRepository,
            FaseUsuarioRepository faseUsuarioRepository) {
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
        this.tareaUsuarioRepository = tareaUsuarioRepository;
        this.faseRepository = faseRepository;
        this.faseUsuarioRepository = faseUsuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<Tarea> getAllTareas() {
        return tareaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Tarea getTareaById(Long id) {
        return tareaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la tarea con id: " + id));
    }

    @Transactional
    public Tarea createTarea(Tarea tarea) {
        tarea.setId(null);
        return tareaRepository.save(tarea);
    }

    @Transactional
    public Tarea updateTarea(Long id, Tarea detalles) {
        Tarea existente = getTareaById(id);

        if (detalles.getTareaPadre() != null && id.equals(detalles.getTareaPadre().getId())) {
            throw new BusinessRuleException("Una tarea no puede ser subtarea de sí misma.");
        }

        existente.setNombre(detalles.getNombre());
        existente.setDescripcion(detalles.getDescripcion());
        existente.setAsignadoA(detalles.getAsignadoA());
        existente.setFechaDeEntrega(detalles.getFechaDeEntrega());
        existente.setEstado(detalles.getEstado());

        return tareaRepository.save(existente);
    }

    @Transactional
    public void deleteTarea(Long id) {
        Tarea existente = getTareaById(id);
        tareaRepository.delete(existente);
    }

    @Transactional
    public TareaUsuario agregarColaborador(Long tareaId, Long usuarioId, RolTarea rol) {
        Tarea tarea = getTareaById(tareaId);
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el usuario con id: " + usuarioId));

        if (tareaUsuarioRepository.existsById(new TareaUsuarioId(tareaId, usuarioId))) {
            throw new BusinessRuleException("El usuario ya está asignado a esta tarea.");
        }

        if (tareaUsuarioRepository.countByIdTareaId(tareaId) >= MAX_USUARIOS_POR_TAREA) {
            throw new BusinessRuleException("Una tarea no puede tener más de " + MAX_USUARIOS_POR_TAREA + " usuarios asignados.");
        }

        return tareaUsuarioRepository.save(new TareaUsuario(tarea, usuario, rol));
    }

    @Transactional
    public Fase agregarFase(Long tareaId, Fase fase) {
        Tarea tarea = getTareaById(tareaId);

        if (faseRepository.countByTareaId(tareaId) >= MAX_FASES_POR_TAREA) {
            throw new BusinessRuleException("Una tarea no puede tener más de " + MAX_FASES_POR_TAREA + " fases.");
        }

        fase.setId(null);
        fase.setTarea(tarea);
        return faseRepository.save(fase);
    }

    @Transactional
    public FaseUsuario asignarUsuarioAFase(Long faseId, Long usuarioId) {
        Fase fase = faseRepository.findById(faseId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la fase con id: " + faseId));

        Long tareaId = fase.getTarea().getId();
        if (!tareaUsuarioRepository.existsByIdTareaIdAndIdUsuarioId(tareaId, usuarioId)) {
            throw new BusinessRuleException("Solo los colaboradores de la tarea pueden asignarse a sus fases.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el usuario con id: " + usuarioId));

        return faseUsuarioRepository.save(new FaseUsuario(fase, usuario));
    }
}
