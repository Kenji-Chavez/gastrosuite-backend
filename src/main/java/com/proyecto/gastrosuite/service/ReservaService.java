package com.proyecto.gastrosuite.service;

import com.proyecto.gastrosuite.model.Mesa;
import com.proyecto.gastrosuite.model.Reserva;
import com.proyecto.gastrosuite.model.Usuario;
import com.proyecto.gastrosuite.repository.MesaRepository;
import com.proyecto.gastrosuite.repository.ReservaRepository;
import com.proyecto.gastrosuite.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final MesaRepository mesaRepository;

    public ReservaService(ReservaRepository reservaRepository, UsuarioRepository usuarioRepository, MesaRepository mesaRepository) {
        this.reservaRepository = reservaRepository;
        this.usuarioRepository = usuarioRepository;
        this.mesaRepository = mesaRepository;
    }

    @Transactional(readOnly = true)
    public List<Reserva> obtenerTodas() {
        return reservaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Reserva> obtenerPorId(Long id) {
        return reservaRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Reserva> obtenerPorUsuario(Long idUsuario) {
        return reservaRepository.findByUsuarioIdUsuario(idUsuario);
    }

    @Transactional(readOnly = true)
    public List<Reserva> obtenerPorRestaurante(Long idRestaurante) {
        return reservaRepository.findByMesaRestauranteIdRestaurante(idRestaurante);
    }

    @Transactional
    public Reserva guardar(Reserva reserva, String usernameActual) {
        // 1. Buscar y asociar el usuario real desde la BD usando el username autenticado o el que trae
        String username = (reserva.getUsuario() != null && reserva.getUsuario().getUsername() != null) 
                          ? reserva.getUsuario().getUsername() 
                          : usernameActual;

        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado para la reserva"));
        reserva.setUsuario(usuario);

        // 2. Buscar y asociar la mesa real desde la BD
        if (reserva.getMesa() != null && reserva.getMesa().getIdMesa() != null) {
            Mesa mesa = mesaRepository.findById(reserva.getMesa().getIdMesa())
                    .orElseThrow(() -> new RuntimeException("Mesa no encontrada"));
            reserva.setMesa(mesa);
        }

        // 3. Estado inicial por defecto (Pendiente de confirmación)
        if (reserva.getEstado() == null) {
            reserva.setEstado(false);
        }

        return reservaRepository.save(reserva);
    }

    @Transactional
    public Optional<Reserva> actualizar(Long id, Reserva reservaDetalles) {
        return reservaRepository.findById(id).map(reserva -> {

            Boolean estadoAnterior = reserva.getEstado();
            Boolean estadoNuevo = reservaDetalles.getEstado();

            reserva.setFechaReserva(reservaDetalles.getFechaReserva());
            reserva.setCantidadPersonas(reservaDetalles.getCantidadPersonas());
            reserva.setEstado(estadoNuevo);

            if (reservaDetalles.getMesa() != null &&
                reservaDetalles.getMesa().getIdMesa() != null) {

                Mesa mesa = mesaRepository
                        .findById(reservaDetalles.getMesa().getIdMesa())
                        .orElseThrow(() -> new RuntimeException("Mesa no encontrada"));

                reserva.setMesa(mesa);
            }

            // Lógica de negocio: Cuando el Admin CONFIRMA la reserva (pasa de false a true)
            // la mesa pasa a estado = false (Ocupada / Reservada).
            // Si la reserva se CANCELA (pasa a false), la mesa vuelve a estar estado = true (Disponible).
            Mesa mesaAsociada = reserva.getMesa();
            if (mesaAsociada != null) {
                if (Boolean.TRUE.equals(estadoNuevo)) {
                    mesaAsociada.setEstado(false); // Mesa Ocupada / Reservada
                    mesaRepository.save(mesaAsociada);
                } else if (Boolean.FALSE.equals(estadoNuevo) && Boolean.TRUE.equals(estadoAnterior)) {
                    mesaAsociada.setEstado(true); // Mesa liberada (Disponible)
                    mesaRepository.save(mesaAsociada);
                }
            }

            if (reservaDetalles.getUsuario() != null &&
                reservaDetalles.getUsuario().getIdUsuario() != null) {

                Usuario usuario = usuarioRepository
                        .findById(reservaDetalles.getUsuario().getIdUsuario())
                        .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

                reserva.setUsuario(usuario);
            }

            return reservaRepository.save(reserva);
        });
    }

    @Transactional
    public Optional<Reserva> confirmarReserva(Long id, String usernameAdmin) {
        return reservaRepository.findById(id).map(reserva -> {
            // Validamos que el admin sea dueño de este restaurante
            validarPropietarioReserva(reserva, usernameAdmin);

            reserva.setEstado(true); // Confirmada
            if (reserva.getMesa() != null) {
                Mesa mesa = reserva.getMesa();
                mesa.setEstado(false); // Ocupada/Reservada
                mesaRepository.save(mesa);
            }
            return reservaRepository.save(reserva);
        });
    }

    @Transactional
    public Optional<Reserva> cancelarReserva(Long id, String usernameAdmin) {
        return reservaRepository.findById(id).map(reserva -> {
            // Validamos propiedad
            validarPropietarioReserva(reserva, usernameAdmin);

            reserva.setEstado(false); // Cancelada
            if (reserva.getMesa() != null) {
                Mesa mesa = reserva.getMesa();
                mesa.setEstado(true); // Disponible
                mesaRepository.save(mesa);
            }
            return reservaRepository.save(reserva);
        });
    }

    @Transactional
    public boolean eliminar(Long id) {
        return reservaRepository.findById(id).map(reserva -> {
            if (reserva.getMesa() != null) {
                Mesa mesa = reserva.getMesa();
                mesa.setEstado(true); // Liberar la mesa antes de eliminar la reserva
                mesaRepository.save(mesa);
            }
            reservaRepository.delete(reserva);
            return true;
        }).orElse(false);
    }

    @Transactional(readOnly = true)
    public List<Reserva> obtenerReservasSegunUsuario(String username) {
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        boolean esAdmin = usuario.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ROLE_ADMIN"));

        if (esAdmin) {
            if (usuario.getRestaurante() != null) {
                Long idRestaurante = usuario.getRestaurante().getIdRestaurante();
                return reservaRepository.findByMesaRestauranteIdRestaurante(idRestaurante);
            } else {
                return List.of();
            }
        } else {
            return reservaRepository.findByUsuarioIdUsuario(usuario.getIdUsuario());
        }
    }

    private void validarPropietarioReserva(Reserva reserva, String usernameAdmin) {
        Usuario admin = usuarioRepository.findByUsername(usernameAdmin)
                .orElseThrow(() -> new RuntimeException("Administrador no encontrado"));

        // Verificamos si es administrador
        boolean esAdmin = admin.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ROLE_ADMIN"));

        if (esAdmin) {
            // Validar que el admin tenga un restaurante y que coincida con el restaurante de la mesa/reserva
            if (admin.getRestaurante() == null ||
                    reserva.getMesa() == null ||
                    reserva.getMesa().getRestaurante() == null ||
                    !admin.getRestaurante().getIdRestaurante().equals(reserva.getMesa().getRestaurante().getIdRestaurante())) {

                throw new RuntimeException("Acceso denegado: Esta reserva no pertenece al restaurante que administras.");
            }
        }
    }
}
