package com.proyecto.gastrosuite.service;

import com.proyecto.gastrosuite.model.Usuario;
import com.proyecto.gastrosuite.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Usuario> obtenerTodos() {
        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> obtenerPorId(Long id) {
        return usuarioRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> obtenerPorUsername(String username) {
        return usuarioRepository.findByUsername(username);
    }

    @Transactional
    public Usuario guardar(Usuario usuario) {
        if (usuario.getPassword() != null && !usuario.getPassword().startsWith("$2a$")
                && !usuario.getPassword().startsWith("$2b$")) {
            usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
        }
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Optional<Usuario> actualizar(Long id, Usuario usuarioDetalles) {
        return usuarioRepository.findById(id).map(usuario -> {
            usuario.setUsername(usuarioDetalles.getUsername());
            if (usuarioDetalles.getPassword() != null && !usuarioDetalles.getPassword().isEmpty()) {
                if (!usuarioDetalles.getPassword().startsWith("$2a$")
                        && !usuarioDetalles.getPassword().startsWith("$2b$")) {
                    usuario.setPassword(passwordEncoder.encode(usuarioDetalles.getPassword()));
                } else {
                    usuario.setPassword(usuarioDetalles.getPassword());
                }
            }
            usuario.setActivo(usuarioDetalles.isActivo());
            if (usuarioDetalles.getRoles() != null) {
                usuario.setRoles(usuarioDetalles.getRoles());
            }
            if (usuarioDetalles.getRestaurante() != null) {
                usuario.setRestaurante(usuarioDetalles.getRestaurante());
            }
            return usuarioRepository.save(usuario);
        });
    }

    @Transactional
    public boolean eliminar(Long id) {
        if (usuarioRepository.existsById(id)) {
            usuarioRepository.deleteById(id);
            return true;
        }
        return false;
    }
}
