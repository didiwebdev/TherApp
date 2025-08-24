package com.therapp.spring.servicios;

import java.util.Date;
import java.util.List;
import java.util.ArrayList;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.therapp.spring.modelo.ComentarioPublicacion;
import com.therapp.spring.modelo.Publicacion;
import com.therapp.spring.modelo.Usuario;
import com.therapp.spring.modelo.Notificacion;
import com.therapp.spring.modelo.RolPublicacion;
import com.therapp.spring.modelo.UsuarioPublicacion;
import com.therapp.spring.repositorios.ComentarioPublicacionRepository;
import com.therapp.spring.repositorios.PublicacionRepository;
import com.therapp.spring.repositorios.UsuarioRepository;
import com.therapp.spring.repositorios.NotificacionRepository;
import com.therapp.spring.dto.ComentarioDTO;
import com.therapp.spring.dto.NotificacionDTO;
import com.therapp.spring.repositorios.LikeComentarioRepository;

@Service
public class ComentarioPublicacionService {

    private final ComentarioPublicacionRepository comentarioPublicacionRepository;
    private final PublicacionRepository publicacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionRepository notificacionRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final LikeComentarioRepository likeComentarioRepository;

    @Autowired
    public ComentarioPublicacionService(ComentarioPublicacionRepository comentarioPublicacionRepository,
                                        PublicacionRepository publicacionRepository,
                                        UsuarioRepository usuarioRepository,
                                        NotificacionRepository notificacionRepository,
                                        SimpMessagingTemplate messagingTemplate,
                                        LikeComentarioRepository likeComentarioRepository) {
        this.comentarioPublicacionRepository = comentarioPublicacionRepository;
        this.publicacionRepository = publicacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionRepository = notificacionRepository;
        this.messagingTemplate = messagingTemplate;
        this.likeComentarioRepository = likeComentarioRepository;
    }

    public ComentarioPublicacion agregarComentario(Long publicacionId, Long usuarioId, String contenido) {
        Publicacion publicacion = publicacionRepository.findById(publicacionId)
                .orElseThrow(() -> new IllegalArgumentException("Publicación no encontrada"));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        ComentarioPublicacion comentario = new ComentarioPublicacion();
        comentario.setPublicacion(publicacion);
        comentario.setUsuario(usuario);
        comentario.setContenido(contenido);
        comentario.setFecha(new Date());
        comentario.setLikes(new ArrayList<>());
        comentarioPublicacionRepository.save(comentario);

        // NOTI
        Usuario autor = publicacion.getUsuarios().stream()
                .filter(up -> up.getRol() == RolPublicacion.AUTOR)
                .map(UsuarioPublicacion::getUsuario)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No se encontró el autor de la publicación"));

        if (!autor.getId().equals(usuarioId)) { // AUTOR != USUARIO
            Notificacion notificacion = new Notificacion();
            notificacion.setUsuario(autor);
            notificacion.setUsuarioLike(usuario);
            notificacion.setPublicacion(publicacion);
            notificacion.setMensaje(" ha comentado en tu publicación:");
            notificacion.setComentarioContenido(contenido);
            notificacion.setFecha(new Date());
            notificacion.setEsSeguimiento(false);
            notificacionRepository.save(notificacion);

            // WS
            NotificacionDTO notificacionDTO = new NotificacionDTO(
                    notificacion.getId(),
                    notificacion.getMensaje(),
                    notificacion.isVista(),
                    notificacion.getFecha(),
                    usuario.getUsername(),
                    usuario.getId(),
                    publicacion.getId(),
                    null, 
                    contenido.length() > 50 ? contenido.substring(0, 50) + "..." : contenido,
                    false,
                    null
            );
            messagingTemplate.convertAndSend("/topic/notificaciones/" + autor.getId(), notificacionDTO);
        }

        return comentario;
    }

    public ComentarioPublicacion agregarRespuesta(Long comentarioPadreId, Long usuarioId, String contenido) {
        ComentarioPublicacion comentarioPadre = comentarioPublicacionRepository.findById(comentarioPadreId)
                .orElseThrow(() -> new IllegalArgumentException("Comentario padre no encontrado"));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        ComentarioPublicacion respuesta = new ComentarioPublicacion();
        respuesta.setComentarioPadre(comentarioPadre);
        respuesta.setPublicacion(comentarioPadre.getPublicacion());
        respuesta.setUsuario(usuario);
        respuesta.setContenido(contenido);
        respuesta.setFecha(new Date());
        comentarioPublicacionRepository.save(respuesta);

        // NOTI
        Usuario autorComentarioPadre = comentarioPadre.getUsuario();
        if (!autorComentarioPadre.getId().equals(usuarioId)) { 
            Notificacion notificacion = new Notificacion();
            notificacion.setUsuario(autorComentarioPadre);
            notificacion.setUsuarioLike(usuario);
            notificacion.setPublicacion(comentarioPadre.getPublicacion());
            notificacion.setMensaje("ha respondido a tu comentario.");
            notificacion.setComentarioContenido(contenido);
            notificacion.setFecha(new Date());
            notificacion.setEsSeguimiento(false);
            notificacionRepository.save(notificacion);

            // WS
            NotificacionDTO notificacionDTO = new NotificacionDTO(
                    notificacion.getId(),
                    notificacion.getMensaje(),
                    notificacion.isVista(),
                    notificacion.getFecha(),
                    usuario.getUsername(),
                    usuario.getId(),
                    comentarioPadre.getPublicacion().getId(),
                    null,
                    contenido.length() > 50 ? contenido.substring(0, 50) + "..." : contenido,
                    false,
                    null
            );
            messagingTemplate.convertAndSend("/topic/notificaciones/" + autorComentarioPadre.getId(), notificacionDTO);
        }

        // NOTI A AUTOR DE LA PUBLICACION
        Usuario autorPublicacion = comentarioPadre.getPublicacion().getUsuarios().stream()
                .filter(up -> up.getRol() == RolPublicacion.AUTOR)
                .map(UsuarioPublicacion::getUsuario)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No se encontró el autor de la publicación"));

        if (!autorPublicacion.getId().equals(usuarioId)) {
            Notificacion notificacion = new Notificacion();
            notificacion.setUsuario(autorPublicacion);
            notificacion.setUsuarioLike(usuario);
            notificacion.setPublicacion(comentarioPadre.getPublicacion());
            notificacion.setMensaje(" ha comentado en tu publicación.");
            notificacion.setFecha(new Date());
            notificacion.setEsSeguimiento(false);
            notificacionRepository.save(notificacion);

            //WS
            NotificacionDTO notificacionDTO = new NotificacionDTO(
                    notificacion.getId(),
                    notificacion.getMensaje(),
                    notificacion.isVista(),
                    notificacion.getFecha(),
                    usuario.getUsername(),
                    usuario.getId(),
                    comentarioPadre.getPublicacion().getId(),
                    null, 
                    contenido.length() > 50 ? contenido.substring(0, 50) + "..." : contenido,
                    false,
                    null
            );
            messagingTemplate.convertAndSend("/topic/notificaciones/" + autorPublicacion.getId(), notificacionDTO);
        }

        return respuesta;
    }

    public void eliminarComentario(Long comentarioId) {
        ComentarioPublicacion comentario = comentarioPublicacionRepository.findById(comentarioId)
                .orElseThrow(() -> new IllegalArgumentException("Comentario no encontrado"));

        likeComentarioRepository.deleteAll(comentario.getLikes());

        List<Notificacion> notificaciones = notificacionRepository.findByPublicacionAndUsuarioLike(comentario.getPublicacion(), comentario.getUsuario());
        for (Notificacion notificacion : notificaciones) {
            notificacionRepository.delete(notificacion);

            // WS
            messagingTemplate.convertAndSend(
                "/topic/notificaciones/" + notificacion.getUsuario().getId(),
                "delete:" + notificacion.getId()
            );
        }

        for (ComentarioPublicacion respuesta : comentario.getRespuestas()) {
            eliminarComentario(respuesta.getId());
        }

        comentarioPublicacionRepository.delete(comentario);
    }

    public List<ComentarioDTO> obtenerComentarios(Long publicacionId, String filtro, Long usuarioId) {
        Publicacion publicacion = publicacionRepository.findById(publicacionId)
                .orElseThrow(() -> new IllegalArgumentException("Publicación no encontrada"));

        List<ComentarioPublicacion> comentarios = comentarioPublicacionRepository.findByPublicacion(publicacion);

        List<ComentarioPublicacion> comentariosPrincipales = comentarios.stream()
                .filter(comentario -> comentario.getComentarioPadre() == null)
                .toList();

        List<ComentarioPublicacion> mutableComentariosPrincipales = new ArrayList<>(comentariosPrincipales);

        if ("relevancia".equalsIgnoreCase(filtro)) {
            mutableComentariosPrincipales.sort((c1, c2) -> Integer.compare(c2.getLikes().size(), c1.getLikes().size())); // MAS LIKES
        } else {
            mutableComentariosPrincipales.sort((c1, c2) -> c2.getFecha().compareTo(c1.getFecha())); // RECIENTES
        }

        return mutableComentariosPrincipales.stream()
                .map(comentario -> mapearComentarioConRespuestas(comentario, usuarioId))
                .toList();
    }

    private ComentarioDTO mapearComentarioConRespuestas(ComentarioPublicacion comentario, Long usuarioId) {
        return ComentarioDTO.builder()
                .id(comentario.getId())
                .contenido(comentario.getContenido())
                .fecha(comentario.getFecha())
                .username(comentario.getUsuario().getUsername())
                .fotoPerfil(comentario.getUsuario().getFotoPerfil())
                .likes(comentario.getLikes().size())
                .liked(comentario.getLikes().stream()
                        .anyMatch(like -> like.getUsuario().getId().equals(usuarioId)))
                .totalRespuestas(comentario.getRespuestas() != null ? comentario.getRespuestas().size() : 0)
                .respuestas(comentario.getRespuestas().stream()
                        .map(respuesta -> mapearComentarioConRespuestas(respuesta, usuarioId))
                        .toList())
                .build();
    }

    public List<ComentarioDTO> obtenerRespuestas(Long comentarioPadreId, int offset, int limit) {
        ComentarioPublicacion comentarioPadre = comentarioPublicacionRepository.findById(comentarioPadreId)
                .orElseThrow(() -> new IllegalArgumentException("Comentario padre no encontrado"));

        Pageable pageable = PageRequest.of(offset / limit, limit);

        List<ComentarioPublicacion> respuestas = comentarioPublicacionRepository.findRespuestasByComentarioPadre(comentarioPadre, pageable);

        return respuestas.stream()
                .map(respuesta -> ComentarioDTO.builder()
                        .id(respuesta.getId())
                        .contenido(respuesta.getContenido())
                        .fecha(respuesta.getFecha())
                        .username(respuesta.getUsuario().getUsername())
                        .fotoPerfil(respuesta.getUsuario().getFotoPerfil())
                        .likes(respuesta.getLikes().size())
                        .liked(false)
                        .build())
                .toList();
    }

   
    public ComentarioPublicacion obtenerComentarioPorId(Long comentarioId) {
        return comentarioPublicacionRepository.findById(comentarioId)
                .orElseThrow(() -> new IllegalArgumentException("Comentario no encontrado con ID: " + comentarioId));
    }
}
