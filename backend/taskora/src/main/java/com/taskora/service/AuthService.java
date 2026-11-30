package com.taskora.service;

import com.taskora.dto.AuthResponse;
import com.taskora.dto.LoginRequest;
import com.taskora.dto.RegisterRequest;
import com.taskora.dto.UserSummary;
import com.taskora.exception.DuplicateResourceException;
import com.taskora.exception.ResourceNotFoundException;
import com.taskora.model.Usuario;
import com.taskora.repository.UsuarioRepository;
import com.taskora.security.JwtService;
import java.util.List;
import java.util.Locale;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // El correo se normaliza en minúsculas para evitar duplicados por capitalización
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Ya existe una cuenta registrada con ese correo electrónico.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(request.getNombre().trim());
        usuario.setEmail(normalizedEmail);
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setActivo(true);

        Usuario saved = usuarioRepository.save(usuario);
        String token = jwtService.generateToken(saved);
        return AuthResponse.bearer(token, UserSummary.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas."));

        if (!usuario.isActivo() || !passwordEncoder.matches(request.getPassword(), usuario.getPasswordHash())) {
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        String token = jwtService.generateToken(usuario);
        return AuthResponse.bearer(token, UserSummary.from(usuario));
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUser(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado."));
        return UserSummary.from(usuario);
    }

    @Transactional(readOnly = true)
    public List<UserSummary> searchActiveUsers(String query) {
        String cleanQuery = query == null ? "" : query.trim();
        if (cleanQuery.isEmpty()) {
            return usuarioRepository.findAll().stream()
                    .filter(Usuario::isActivo)
                    .limit(10)
                    .map(UserSummary::from)
                    .toList();
        }
        return usuarioRepository
                .findTop10ByActivoTrueAndEmailContainingIgnoreCaseOrActivoTrueAndNombreContainingIgnoreCase(
                        cleanQuery, cleanQuery)
                .stream()
                .map(UserSummary::from)
                .toList();
    }
}
