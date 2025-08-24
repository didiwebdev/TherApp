package com.therapp.spring.servicios;

import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.therapp.spring.modelo.ContenidoPublicacion;
import com.therapp.spring.modelo.LikePublicacion;
import com.therapp.spring.modelo.Notificacion;
import com.therapp.spring.modelo.Publicacion;
import com.therapp.spring.modelo.RolPublicacion;
import com.therapp.spring.modelo.Usuario;
import com.therapp.spring.modelo.UsuarioPublicacion;
import com.therapp.spring.repositorios.LikePublicacionRepository;
import com.therapp.spring.repositorios.NotificacionRepository;
import com.therapp.spring.repositorios.PublicacionRepository;
import com.therapp.spring.repositorios.UsuarioRepository;
import com.therapp.spring.dto.NotificacionDTO;

@Service
public class LikePublicacionService {

    private final LikePublicacionRepository likePublicacionRepository;
    private final PublicacionRepository publicacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificacionRepository notificacionRepository;

    @Autowired
    public LikePublicacionService(LikePublicacionRepository likePublicacionRepository,
                                  PublicacionRepository publicacionRepository,
                                  UsuarioRepository usuarioRepository,
                                  SimpMessagingTemplate messagingTemplate,
                                  NotificacionRepository notificacionRepository) {
        this.likePublicacionRepository = likePublicacionRepository;
        this.publicacionRepository = publicacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.messagingTemplate = messagingTemplate;
        this.notificacionRepository = notificacionRepository;
    }

    public void darLike(Long publicacionId, Long usuarioId) {
        Publicacion publicacion = publicacionRepository.findById(publicacionId)
                .orElseThrow(() -> new IllegalArgumentException("Publicación no encontrada"));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (likePublicacionRepository.findByUsuarioAndPublicacion(usuario, publicacion).isPresent()) {
            throw new IllegalStateException("El usuario ya ha dado like a esta publicación");
        }

        LikePublicacion like = new LikePublicacion();
        like.setPublicacion(publicacion);
        like.setUsuario(usuario);
        like.setFecha(new Date());
        likePublicacionRepository.save(like);

        Usuario autor = publicacion.getUsuarios().stream()
                .filter(up -> up.getRol() == RolPublicacion.AUTOR)
                .map(UsuarioPublicacion::getUsuario)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No se encontró el autor de la publicación"));

        if (autor.getId().equals(usuarioId)) {
            return;
        }

        // NOTI
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(autor); 
        notificacion.setUsuarioLike(usuario); 
        notificacion.setPublicacion(publicacion); 

        String mensaje = " ha dado like a tu publicación.";
        String preview = null;

        if (publicacion.getContenidos() == null || publicacion.getContenidos().isEmpty()) {
            // NO HAY MULTIMEDIA
            String texto = publicacion.getTexto();
            mensaje += " \"" + (texto.length() > 50 ? texto.substring(0, 50) + "..." : texto) + "\"";
        } else {
            // HAY MULTIMEDIA
            ContenidoPublicacion contenido = publicacion.getContenidos().get(0);
            preview = "http://localhost:5000/api/multimedia/files/" + contenido.getUrl();
        }

        notificacion.setMensaje(mensaje);
        notificacion.setFecha(new Date());
        notificacion.setEsSeguimiento(false); 
        notificacionRepository.save(notificacion);

        NotificacionDTO notificacionDTO = new NotificacionDTO(
                notificacion.getId(),
                mensaje,
                notificacion.isVista(),
                notificacion.getFecha(),
                usuario.getUsername(),
                usuario.getId(),
                publicacion.getId(),
                preview,
                null,
                false,
                null
        );

        messagingTemplate.convertAndSend("/topic/notificaciones/" + autor.getId(), notificacionDTO);
    }

    public void quitarLike(Long publicacionId, Long usuarioId) {
        Publicacion publicacion = publicacionRepository.findById(publicacionId)
                .orElseThrow(() -> new IllegalArgumentException("Publicación no encontrada"));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        LikePublicacion like = likePublicacionRepository.findByUsuarioAndPublicacion(usuario, publicacion)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no ha dado like a esta publicación"));

        likePublicacionRepository.delete(like);

        notificacionRepository.findByUsuarioLikeAndPublicacion(usuario, publicacion)
            .ifPresent(notificacion -> {
                notificacionRepository.delete(notificacion);

                messagingTemplate.convertAndSend(
                    "/topic/notificaciones/" + notificacion.getUsuario().getId(),
                    "delete:" + notificacion.getId()
                );
            });
    }
}
