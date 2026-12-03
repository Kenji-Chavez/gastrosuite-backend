package com.proyecto.gastrosuite.controller;

import com.proyecto.gastrosuite.model.Rol;
import com.proyecto.gastrosuite.model.Restaurante;
import com.proyecto.gastrosuite.model.Usuario;
import com.proyecto.gastrosuite.repository.RolRepository;
import com.proyecto.gastrosuite.repository.RestauranteRepository;
import com.proyecto.gastrosuite.repository.UsuarioRepository;
import com.proyecto.gastrosuite.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final RestauranteRepository restauranteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(AuthenticationManager authenticationManager,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            RestauranteRepository restauranteRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.restauranteRepository = restauranteRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/registro")
    @Transactional
    public ResponseEntity<?> registrar(@RequestBody Usuario usuario) {
        if (usuarioRepository.existsByUsername(usuario.getUsername())) {
            Map<String, String> error = new HashMap<>();
            error.put("mensaje", "El nombre de usuario ya está registrado");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }

        // 1. Encriptar la contraseña con BCrypt
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
        usuario.setActivo(true);

        // 2. Gestionar la entidad Restaurante
        if (usuario.getRestaurante() != null) {
            Restaurante rest = usuario.getRestaurante();
            if (rest.getIdRestaurante() != null) {
                restauranteRepository.findById(rest.getIdRestaurante()).ifPresent(usuario::setRestaurante);
            } else {
                // Si es un restaurante nuevo con su nombre, dirección, teléfono, estado
                Restaurante nuevoRest = restauranteRepository.save(rest);
                usuario.setRestaurante(nuevoRest);
            }
        }

        // 3. Los roles NO los decide el cliente: se asignan en el servidor
        String nombreRol = (usuario.getRestaurante() != null) ? "ROLE_ADMIN" : "ROLE_CLIENTE";
        Rol rol = rolRepository.findByNombre(nombreRol)
                .orElseGet(() -> rolRepository.save(new Rol(nombreRol)));

        List<Rol> rolesAsignados = new ArrayList<>();
        rolesAsignados.add(rol);
        usuario.setRoles(rolesAsignados);
        Usuario guardado = usuarioRepository.save(usuario);

        Map<String, Object> response = new HashMap<>();
        response.put("mensaje", "Usuario registrado exitosamente");
        response.put("idUsuario", guardado.getIdUsuario());
        response.put("username", guardado.getUsername());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");

        // 1. Autenticar credenciales
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("mensaje", "Credenciales inválidas"));
        }

        SecurityContextHolder.getContext().setAuthentication(authentication);

        // 2. Obtener UserDetails y generar token
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String token = jwtUtil.generarToken(userDetails);

        // 3. Extraer la lista de roles
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        // Buscar al usuario en la BD para obtener su restaurante
        Usuario usuario = usuarioRepository.findByUsername(username).orElse(null);

        // 4. Devolver la respuesta completa incluyendo el idRestaurante (si lo tiene)
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("tipo", "Bearer");
        response.put("username", userDetails.getUsername());
        response.put("roles", roles);

        if (usuario != null && usuario.getRestaurante() != null) {
            response.put("idRestaurante", usuario.getRestaurante().getIdRestaurante());
        }

        return ResponseEntity.ok(response);
    }
}