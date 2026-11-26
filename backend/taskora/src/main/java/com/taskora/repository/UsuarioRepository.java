package com.taskora.repository;

import com.taskora.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<Usuario> findTop10ByActivoTrueAndEmailContainingIgnoreCaseOrActivoTrueAndNombreContainingIgnoreCase(
            String email, String nombre);
}
