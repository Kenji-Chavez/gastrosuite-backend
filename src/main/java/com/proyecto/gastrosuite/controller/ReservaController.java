package com.proyecto.gastrosuite.controller;

import com.proyecto.gastrosuite.model.Reserva;
import com.proyecto.gastrosuite.service.ReservaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    // 1. LEER (Obtener las reservas)
    @GetMapping
    public ResponseEntity<List<Reserva>> obtenerReservas(Principal principal) {
        String username = principal.getName();
        return ResponseEntity.ok(reservaService.obtenerReservasSegunUsuario(username));
    }

    // 2. LEER (Obtener reserva por ID)
    @GetMapping("/{id}")
    public ResponseEntity<Reserva> obtenerPorId(@PathVariable Long id) {
        return reservaService.obtenerPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 2.1 LEER (Obtener todas las reservas de un usuario/cliente)
    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<Reserva>> obtenerPorUsuario(@PathVariable Long idUsuario) {
        return ResponseEntity.ok(reservaService.obtenerPorUsuario(idUsuario));
    }

    // 2.2 LEER (Obtener todas las reservas recibidas por un restaurante)
    @GetMapping("/restaurante/{idRestaurante}")
    public ResponseEntity<List<Reserva>> obtenerPorRestaurante(@PathVariable Long idRestaurante) {
        return ResponseEntity.ok(reservaService.obtenerPorRestaurante(idRestaurante));
    }

    // 3. CREAR (Guardar una nueva reserva)
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Reserva reserva, Principal principal) {
        try {
            Reserva nuevaReserva = reservaService.guardar(reserva, principal.getName());
            return ResponseEntity.ok(nuevaReserva);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // 4. ACTUALIZAR (Modificar una reserva existente)
    @PutMapping("/{id}")
    public ResponseEntity<Reserva> actualizar(@PathVariable Long id, @RequestBody Reserva reservaDetalles) {
        return reservaService.actualizar(id, reservaDetalles)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 4.1 CONFIRMAR (El administrador confirma la reserva -> reserva=true y mesa=false)
    @PutMapping("/{id}/confirmar")
    public ResponseEntity<?> confirmar(@PathVariable("id") Long id, Principal principal) {
        try {
            return reservaService.confirmarReserva(id, principal.getName())
                    .map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        }
    }

    // 4.2 CANCELAR (Se cancela la reserva -> reserva=false y mesa=true)
    @PutMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelar(@PathVariable("id") Long id, Principal principal) {
        try {
            return reservaService.cancelarReserva(id, principal.getName())
                    .map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        }
    }

    // 5. ELIMINAR (Borrar una reserva por ID)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (reservaService.eliminar(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
