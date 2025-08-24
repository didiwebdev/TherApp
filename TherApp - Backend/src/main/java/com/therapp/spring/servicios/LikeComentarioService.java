package com.therapp.spring.servicios;

import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import com.therapp.spring.modelo.LikeComentario;
import com.therapp.spring.modelo.ComentarioPublicacion;
import com.therapp.spring.modelo.ContenidoPublicacion;
import com.therapp.spring.modelo.Usuario;
import com.therapp.spring.modelo.Notificacion;
import com.therapp.spring.dto.NotificacionDTO;
import com.therapp.spring.repositorios.LikeComentarioRepository;
import com.therapp.spring.repositorios.ComentarioPublicacionRepository;
import com.therapp.spring.repositorios.UsuarioRepository;
import com.therapp.spring.repositorios.NotificacionRepository;

@Service
public class LikeComentarioService {

    private final LikeComentarioRepository likeComentarioRepository;
    private final ComentarioPublicacionRepository comentarioPublicacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionRepository notificacionRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    public LikeComentarioService(LikeComentarioRepository likeComentarioRepository,
                                 ComentarioPublicacionRepository comentarioPublicacionRepository,
                                 UsuarioRepository usuarioRepository,
                                 NotificacionRepository notificacionRepository,
                                 SimpMessagingTemplate messagingTemplate) {
        this.likeComentarioRepository = likeComentarioRepository;
        this.comentarioPublicacionRepository = comentarioPublicacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionRepository = notificacionRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public void darLike(Long comentarioId, Long usuarioId) {
        ComentarioPublicacion comentario = comentarioPublicacionRepository.findById(comentarioId)
                .orElseThrow(() -> new IllegalArgumentException("Comentario no encontrado"));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (likeComentarioRepository.findByUsuarioAndComentario(usuario, comentario).isPresent()) {
            throw new IllegalStateException("El usuario ya ha dado like a este comentario");
        }

        LikeComentario like = new LikeComentario();
        like.setComentario(comentario);
        like.setUsuario(usuario);
        like.setFecha(new Date());
        likeComentarioRepository.save(like);

        // NOTI
        Usuario autorComentario = comentario.getUsuario();
        if (!autorComentario.getId().equals(usuarioId)) { 
            Notificacion notificacion = new Notificacion();
            notificacion.setUsuario(autorComentario);
            notificacion.setUsuarioLike(usuario);
            notificacion.setComentarioId(comentario.getId());
            notificacion.setComentarioContenido(comentario.getContenido());
            notificacion.setPublicacion(comentario.getPublicacion());
            notificacion.setMensaje(" ha dado like a tu comentario:");
            notificacion.setFecha(new Date());
            notificacion.setEsSeguimiento(false);
            notificacionRepository.save(notificacion);

            // WS
            String preview = null;
            if (comentario.getPublicacion().getContenidos() != null && !comentario.getPublicacion().getContenidos().isEmpty()) {
                ContenidoPublicacion contenido = comentario.getPublicacion().getContenidos().get(0);
                preview = "http://localhost:5000/api/multimedia/files/" + contenido.getUrl();
            }

            NotificacionDTO notificacionDTO = new NotificacionDTO(
                    notificacion.getId(),
                    notificacion.getMensaje(),
                    notificacion.isVista(),
                    notificacion.getFecha(),
                    usuario.getUsername(),
                    usuario.getId(),
                    comentario.getPublicacion().getId(),
                    preview,
                    comentario.getContenido(),
                    false,
                    null
            );
            messagingTemplate.convertAndSend("/topic/notificaciones/" + autorComentario.getId(), notificacionDTO);
        }
    }

    public void quitarLike(Long comentarioId, Long usuarioId) {
        ComentarioPublicacion comentario = comentarioPublicacionRepository.findById(comentarioId)
                .orElseThrow(() -> new IllegalArgumentException("Comentario no encontrado"));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        LikeComentario like = likeComentarioRepository.findByUsuarioAndComentario(usuario, comentario)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no ha dado like a este comentario"));

        likeComentarioRepository.delete(like);

        notificacionRepository.findByUsuarioLikeAndComentarioId(usuario, comentarioId)
                .ifPresent(notificacion -> {
                    notificacionRepository.delete(notificacion);

                    messagingTemplate.convertAndSend(
                            "/topic/notificaciones/" + notificacion.getUsuario().getId(),
                            "delete:" + notificacion.getId()
                    );
                });
    }
}
