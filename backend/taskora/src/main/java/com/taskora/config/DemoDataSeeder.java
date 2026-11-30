package com.taskora.config;

import com.taskora.model.EstadoTarea;
import com.taskora.model.Fase;
import com.taskora.model.FaseUsuario;
import com.taskora.model.RolTarea;
import com.taskora.model.Tarea;
import com.taskora.model.TareaUsuario;
import com.taskora.model.Usuario;
import com.taskora.repository.FaseRepository;
import com.taskora.repository.FaseUsuarioRepository;
import com.taskora.repository.TareaRepository;
import com.taskora.repository.TareaUsuarioRepository;
import com.taskora.repository.UsuarioRepository;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga usuarios y tareas de ejemplo al iniciar si aún no existen en la base de datos.
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final TareaRepository tareaRepository;
    private final TareaUsuarioRepository tareaUsuarioRepository;
    private final FaseRepository faseRepository;
    private final FaseUsuarioRepository faseUsuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(
            UsuarioRepository usuarioRepository,
            TareaRepository tareaRepository,
            TareaUsuarioRepository tareaUsuarioRepository,
            FaseRepository faseRepository,
            FaseUsuarioRepository faseUsuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.tareaRepository = tareaRepository;
        this.tareaUsuarioRepository = tareaUsuarioRepository;
        this.faseRepository = faseRepository;
        this.faseUsuarioRepository = faseUsuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Evita duplicar datos en reinicios posteriores
        if (usuarioRepository.existsByEmailIgnoreCase("julian@taskora.com")) {
            return;
        }

        Usuario julian = createUser("Julian Lozano", "julian@taskora.com", "Taskora123*");
        Usuario laura = usuarioRepository.findByEmailIgnoreCase("laura@taskora.com")
                .orElseGet(() -> createUser("Laura Gomez", "laura@taskora.com", "Taskora123*"));

        LocalDate hoy = LocalDate.now();

        // Tarea principal compartida con subtarea, equipo y 3 fases de avance
        Tarea demoTask = createTask(
                "Preparar demo final de Taskora",
                "Organizar guion de 4 minutos, datos de ejemplo y flujo en vivo en navegador.",
                "Julian Lozano",
                hoy.plusDays(3),
                EstadoTarea.EN_PROCESO,
                julian,
                null);
        tareaUsuarioRepository.save(new TareaUsuario(demoTask, julian, RolTarea.PROPIETARIO));
        tareaUsuarioRepository.save(new TareaUsuario(demoTask, laura, RolTarea.COLABORADOR));

        Tarea subtask = createTask(
                "Validar flujo de login y F5",
                "Comprobar que la sesion HttpOnly persista al recargar el navegador.",
                "Laura Gomez",
                hoy.plusDays(1),
                EstadoTarea.HECHO,
                julian,
                demoTask);
        tareaUsuarioRepository.save(new TareaUsuario(subtask, julian, RolTarea.PROPIETARIO));
        tareaUsuarioRepository.save(new TareaUsuario(subtask, laura, RolTarea.COLABORADOR));

        Fase fase1 = createPhase(demoTask, 1, "Definir estructura del guion",
                "Resumir los momentos clave en 6 diapositivas.", EstadoTarea.HECHO, hoy.plusDays(1));
        Fase fase2 = createPhase(demoTask, 2, "Cargar datos de prueba en MySQL",
                "Verificar usuarios, subtareas y fases precargadas.", EstadoTarea.EN_PROCESO, hoy.plusDays(2));
        Fase fase3 = createPhase(demoTask, 3, "Ensayar exposicion en vivo",
                "Cronometrar los 4 minutos con la aplicacion abierta.", EstadoTarea.POR_HACER, hoy.plusDays(3));

        assignToPhase(fase1, julian, true);
        assignToPhase(fase2, julian, true);
        assignToPhase(fase2, laura, false);
        assignToPhase(fase3, julian, false);
        assignToPhase(fase3, laura, false);

        // Tarea propia en estado POR HACER
        Tarea securityTask = createTask(
                "Revisar seguridad y permisos JWT",
                "Confirmar que solo el propietario pueda eliminar tareas o quitar colaboradores.",
                "Julian Lozano",
                hoy.plusDays(5),
                EstadoTarea.POR_HACER,
                julian,
                null);
        tareaUsuarioRepository.save(new TareaUsuario(securityTask, julian, RolTarea.PROPIETARIO));
        createPhase(securityTask, 1, "Auditar endpoints protegidos",
                "Validar respuestas 401 y 403 en rutas privadas.", EstadoTarea.POR_HACER, hoy.plusDays(4));

        // Tarea propia completada
        Tarea doneTask = createTask(
                "Conectar frontend Vanilla con MySQL",
                "Reemplazar localStorage por peticiones fetch con manejo de errores.",
                "Julian Lozano",
                hoy.plusDays(2),
                EstadoTarea.HECHO,
                julian,
                null);
        tareaUsuarioRepository.save(new TareaUsuario(doneTask, julian, RolTarea.PROPIETARIO));

        // Tarea creada por Laura y compartida con Julian para demostrar permisos de solo lectura
        Tarea sharedTask = createTask(
                "Disenar tarjetas y filtros del tablero",
                "Mostrar badges de propiedad, subtareas y avance de fases en la vista.",
                "Laura Gomez",
                hoy.plusDays(4),
                EstadoTarea.REVISION,
                laura,
                null);
        tareaUsuarioRepository.save(new TareaUsuario(sharedTask, laura, RolTarea.PROPIETARIO));
        tareaUsuarioRepository.save(new TareaUsuario(sharedTask, julian, RolTarea.COLABORADOR));
    }

    private Usuario createUser(String nombre, String email, String rawPassword) {
        Usuario user = new Usuario();
        user.setNombre(nombre);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setActivo(true);
        return usuarioRepository.save(user);
    }

    private Tarea createTask(
            String nombre,
            String descripcion,
            String asignadoA,
            LocalDate fechaDeEntrega,
            EstadoTarea estado,
            Usuario creador,
            Tarea padre) {
        Tarea tarea = new Tarea();
        tarea.setNombre(nombre);
        tarea.setDescripcion(descripcion);
        tarea.setAsignadoA(asignadoA);
        tarea.setFechaDeEntrega(fechaDeEntrega);
        tarea.setEstado(estado);
        tarea.setCreador(creador);
        tarea.setTareaPadre(padre);
        return tareaRepository.save(tarea);
    }

    private Fase createPhase(
            Tarea tarea,
            int numeroFase,
            String nombre,
            String descripcion,
            EstadoTarea estado,
            LocalDate fechaDeEntrega) {
        Fase fase = new Fase();
        fase.setTarea(tarea);
        fase.setNumeroFase(numeroFase);
        fase.setNombre(nombre);
        fase.setDescripcion(descripcion);
        fase.setEstado(estado);
        fase.setFechaDeEntrega(fechaDeEntrega);
        return faseRepository.save(fase);
    }

    private void assignToPhase(Fase fase, Usuario usuario, boolean completado) {
        FaseUsuario fu = new FaseUsuario(fase, usuario);
        fu.setCompletadoPorUsuario(completado);
        faseUsuarioRepository.save(fu);
    }
}
