package com.proyecto.gastrosuite.config;

import com.proyecto.gastrosuite.model.Restaurante;
import com.proyecto.gastrosuite.model.Rol;
import com.proyecto.gastrosuite.model.Usuario;
import com.proyecto.gastrosuite.repository.RestauranteRepository;
import com.proyecto.gastrosuite.repository.RolRepository;
import com.proyecto.gastrosuite.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;
    private final RolRepository rolRepository;
    private final RestauranteRepository restauranteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(JdbcTemplate jdbcTemplate,
                           RolRepository rolRepository,
                           RestauranteRepository restauranteRepository,
                           UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder) {
        this.jdbcTemplate = jdbcTemplate;
        this.rolRepository = rolRepository;
        this.restauranteRepository = restauranteRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        Rol rolAdmin = asegurarRol(1L, "ROLE_ADMIN");
        Rol rolCliente = asegurarRol(2L, "ROLE_CLIENTE");

        Restaurante restaurante = restauranteRepository.findByNombre("Restaurante La Casserole")
                .orElseGet(() -> restauranteRepository.save(new Restaurante(
                        "Restaurante La Casserole",
                        "Av. Primavera 123, Surco",
                        "999888777",
                        true)));

        crearAdministradorSiNoExiste("admin_gustavo", "123", rolAdmin, restaurante);
        crearAdministradorSiNoExiste("cliente_kenji", "123", rolCliente, null);
    }

    private Rol asegurarRol(Long id, String nombre) {
        return rolRepository.findById(id)
                .map(rol -> {
                    if (!nombre.equals(rol.getNombre())) {
                        throw new IllegalStateException(
                                "El rol con ID " + id + " debe ser " + nombre
                                        + ", pero actualmente es " + rol.getNombre());
                    }
                    return rol;
                })
                .orElseGet(() -> {
                    if (rolRepository.findByNombre(nombre).isPresent()) {
                        throw new IllegalStateException(
                                "El rol " + nombre + " ya existe con un ID distinto de " + id);
                    }
                    jdbcTemplate.update("INSERT INTO rol (id, nombre) VALUES (?, ?)", id, nombre);
                    return rolRepository.findById(id)
                            .orElseThrow(() -> new IllegalStateException("No se pudo crear el rol " + nombre));
                });
    }

    private void crearAdministradorSiNoExiste(String username, String password, Rol rolAdmin,
                                              Restaurante restaurante) {
        if (usuarioRepository.existsByUsername(username)) {
            return;
        }

        Usuario administrador = new Usuario();
        administrador.setUsername(username);
        administrador.setPassword(passwordEncoder.encode(password));
        administrador.setActivo(true);
        administrador.setRoles(List.of(rolAdmin));
        administrador.setRestaurante(restaurante);
        usuarioRepository.save(administrador);
    }
}