package com.proyecto.gastrosuite.controller;

import com.proyecto.gastrosuite.model.Restaurante;
import com.proyecto.gastrosuite.model.Usuario;
import com.proyecto.gastrosuite.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // 1. LEER (Obtener todos los usuarios)
    @GetMapping
    public ResponseEntity<List<Usuario>> obtenerTodos() {
        return ResponseEntity.ok(usuarioService.obtenerTodos());
    }

    // 2. LEER (Obtener usuario por ID)
    @GetMapping("/{id}")
    public ResponseEntity<Usuario> obtenerPorId(@PathVariable Long id) {
        return usuarioService.obtenerPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 3. CREAR (Registrar nuevo usuario/admin/cliente)
    @PostMapping
    public ResponseEntity<Usuario> crear(@RequestBody Usuario usuario) {
        Usuario nuevoUsuario = usuarioService.guardar(usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevoUsuario);
    }

    // 4. ACTUALIZAR (Modificar datos de un usuario)
    @PutMapping("/{id}")
    public ResponseEntity<Usuario> actualizar(@PathVariable Long id, @RequestBody Usuario usuarioDetalles) {
        return usuarioService.actualizar(id, usuarioDetalles)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 5. ELIMINAR (Borrar un usuario)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (usuarioService.eliminar(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    // 6. OBTENER MI PROPIO PERFIL (Cliente o Administrador)
    @GetMapping("/perfil")
    public ResponseEntity<Usuario> obtenerPerfilPropio(Principal principal) {
        String username = principal.getName();
        return usuarioService.obtenerPorUsername(username)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 7. ACTUALIZAR MI PROPIO PERFIL (Cliente o Administrador)
    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfilPropio(
            Principal principal,
            @RequestBody Usuario usuarioDetalles) {

        String usernameActual = principal.getName();

        return usuarioService.obtenerPorUsername(usernameActual)
                .map(usuarioEnBD -> {

                    // 1. Actualizar username
                    if (usuarioDetalles.getUsername() != null &&
                            !usuarioDetalles.getUsername().isBlank()) {

                        usuarioEnBD.setUsername(
                                usuarioDetalles.getUsername().trim());
                    }

                    // 2. Actualizar contraseña si se proporcionó una nueva
                    if (usuarioDetalles.getPassword() != null &&
                            !usuarioDetalles.getPassword().isBlank()) {

                        usuarioEnBD.setPassword(usuarioDetalles.getPassword());
                    }

                    // 3. Actualizar datos del restaurante
                    if (usuarioDetalles.getRestaurante() != null) {

                        Restaurante restauranteActual = usuarioEnBD.getRestaurante();

                        if (restauranteActual == null) {
                            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                    .body(Map.of(
                                            "mensaje",
                                            "No tienes un restaurante asociado."));
                        }

                        Restaurante restauranteRecibido = usuarioDetalles.getRestaurante();

                        if (restauranteRecibido.getNombre() != null) {
                            restauranteActual.setNombre(
                                    restauranteRecibido.getNombre().trim());
                        }

                        if (restauranteRecibido.getDireccion() != null) {
                            restauranteActual.setDireccion(
                                    restauranteRecibido.getDireccion().trim());
                        }

                        if (restauranteRecibido.getTelefono() != null) {
                            restauranteActual.setTelefono(
                                    restauranteRecibido.getTelefono().trim());
                        }
                    }

                    usuarioService.guardar(usuarioEnBD);

                    return ResponseEntity.ok(
                            Map.of("mensaje", "Perfil actualizado correctamente."));

                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
