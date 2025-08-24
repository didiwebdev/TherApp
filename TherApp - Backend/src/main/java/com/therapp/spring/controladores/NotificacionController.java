package com.therapp.spring.controladores;

import com.therapp.spring.dto.NotificacionDTO;
import com.therapp.spring.modelo.Notificacion;
import com.therapp.spring.modelo.ContenidoPublicacion;
import com.therapp.spring.repositorios.NotificacionRepository;
import com.therapp.spring.repositorios.SeguidorRepository;
import com.therapp.spring.repositorios.UsuarioRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;


import java.util.List;

@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final SimpMessagingTemplate messagingTemplate;
    private final NotificacionRepository notificacionRepository;
    private final SeguidorRepository seguidorRepository;
    private final UsuarioRepository usuarioRepository;

    public NotificacionController(SimpMessagingTemplate messagingTemplate, NotificacionRepository notificacionRepository, SeguidorRepository seguidorRepository, UsuarioRepository usuarioRepository) {
        this.messagingTemplate = messagingTemplate;
        this.notificacionRepository = notificacionRepository;
        this.seguidorRepository = seguidorRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/{usuarioId}")
    public List<NotificacionDTO> obtenerNotificaciones(@PathVariable Long usuarioId) {
        return notificacionRepository.findByUsuarioIdOrderByFechaDesc(usuarioId)
            .stream()
            .map(notificacion -> {
                String preview = null;
                String comentarioContenido = null;

                // PRIMER CONTENIDO
                if (notificacion.getPublicacion() != null && notificacion.getPublicacion().getContenidos() != null) {
                    List<ContenidoPublicacion> contenidos = notificacion.getPublicacion().getContenidos();
                    if (!contenidos.isEmpty()) {
                        ContenidoPublicacion primerContenido = contenidos.get(0);
                        preview = "http://localhost:5000/api/multimedia/files/" + primerContenido.getUrl();
                    }
                }

                // CONTENIDO DE COMENTARIOS
                if (notificacion.getMensaje().contains("comentado") || notificacion.getMensaje().contains("respondido")) {
                    comentarioContenido = notificacion.getMensaje();
                }

                //VERIFICAR SEGUIMIENTO
                boolean siguiendo = false;
                if (notificacion.getEsSeguimiento() && notificacion.getUsuarioLike() != null) {
                    siguiendo = seguidorRepository.findByUsuarioSeguidorAndUsuarioSeguido(
                        usuarioRepository.findById(usuarioId).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado")),
                        notificacion.getUsuarioLike()
                    ).isPresent();
                }

                return new NotificacionDTO(
                    notificacion.getId(),
                    notificacion.getMensaje(),
                    notificacion.isVista(),
                    notificacion.getFecha(),
                    notificacion.getUsuarioLike() != null ? notificacion.getUsuarioLike().getUsername() : "Desconocido",
                    notificacion.getUsuarioLike() != null ? notificacion.getUsuarioLike().getId() : null,
                    notificacion.getPublicacion() != null ? notificacion.getPublicacion().getId() : null,
                    preview,
                    notificacion.getComentarioContenido(),
                    notificacion.getEsSeguimiento(),
                    siguiendo
                );
            })
            .toList();
    }

    @PostMapping("/{id}/marcar-vista")
    public void marcarNotificacionVista(@PathVariable Long id) {
        Notificacion notificacion = notificacionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notificación no encontrada"));
        notificacion.setVista(true);
        notificacionRepository.save(notificacion);
    }

    @PostMapping("/marcar-todas-vistas/{usuarioId}")
    public void marcarTodasNotificacionesVistas(@PathVariable Long usuarioId) {
        List<Notificacion> notificacionesNoVistas = notificacionRepository.findByUsuarioIdOrderByFechaDesc(usuarioId)
                .stream()
                .filter(notificacion -> !notificacion.isVista())
                .toList();

        notificacionesNoVistas.forEach(notificacion -> notificacion.setVista(true));
        notificacionRepository.saveAll(notificacionesNoVistas);
    }
}
