package com.therapp.spring.controladores;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;

import com.therapp.spring.dto.ComentarioDTO;
import com.therapp.spring.modelo.ComentarioPublicacion;
import com.therapp.spring.servicios.ComentarioPublicacionService;
import com.therapp.spring.servicios.LikeComentarioService;

import java.util.List;

@RestController
@RequestMapping("/api/publicaciones")
public class ComentarioPublicacionController {

    private final ComentarioPublicacionService comentarioPublicacionService;
    private final LikeComentarioService likeComentarioService;

    @Autowired
    public ComentarioPublicacionController(ComentarioPublicacionService comentarioPublicacionService, LikeComentarioService likeComentarioService) {
        this.comentarioPublicacionService = comentarioPublicacionService;
        this.likeComentarioService = likeComentarioService;
    }

    @PostMapping(value = "/{publicacionId}/comentarios", consumes = MediaType.TEXT_PLAIN_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ComentarioDTO agregarComentario(
            @PathVariable Long publicacionId,
            @RequestParam Long usuarioId,
            @RequestBody String contenido) {
        ComentarioPublicacion comentario = comentarioPublicacionService.agregarComentario(publicacionId, usuarioId, contenido);
        return ComentarioDTO.builder()
                .id(comentario.getId())
                .contenido(comentario.getContenido())
                .fecha(comentario.getFecha())
                .username(comentario.getUsuario().getUsername())
                .fotoPerfil(comentario.getUsuario().getFotoPerfil())
                .likes(comentario.getLikes() != null ? comentario.getLikes().size() : 0)
                .liked(false)
                .build();
    }

    @PostMapping("/comentarios/{comentarioPadreId}/respuestas")
    public ComentarioDTO agregarRespuesta(
            @PathVariable Long comentarioPadreId,
            @RequestParam Long usuarioId,
            @RequestBody String contenido) {
        ComentarioPublicacion respuesta = comentarioPublicacionService.agregarRespuesta(comentarioPadreId, usuarioId, contenido);
        return ComentarioDTO.builder()
                .id(respuesta.getId())
                .contenido(respuesta.getContenido())
                .fecha(respuesta.getFecha())
                .username(respuesta.getUsuario().getUsername())
                .fotoPerfil(respuesta.getUsuario().getFotoPerfil())
                .likes(0)
                .liked(false)
                .build();
    }

    @DeleteMapping("/comentarios/{comentarioId}")
    public void eliminarComentario(@PathVariable Long comentarioId, @RequestParam Long usuarioId) {
        ComentarioPublicacion comentario = comentarioPublicacionService.obtenerComentarioPorId(comentarioId);

    
        if (!comentario.getUsuario().getId().equals(usuarioId) &&
            !comentario.getPublicacion().getUsuarios().stream()
                .anyMatch(up -> up.getUsuario().getId().equals(usuarioId))) {
            throw new IllegalStateException("No tienes permiso para eliminar este comentario");
        }

        comentarioPublicacionService.eliminarComentario(comentarioId);
    }

    @GetMapping("/{publicacionId}/comentarios")
    public List<ComentarioDTO> obtenerComentarios(
            @PathVariable Long publicacionId,
            @RequestParam(defaultValue = "fecha") String filtro,
            @RequestParam Long usuarioId) {
        return comentarioPublicacionService.obtenerComentarios(publicacionId, filtro, usuarioId);
    }

    @GetMapping("/comentarios/{comentarioId}/respuestas")
    public List<ComentarioDTO> obtenerRespuestas(
            @PathVariable Long comentarioId,
            @RequestParam int offset,
            @RequestParam int limit) {
        return comentarioPublicacionService.obtenerRespuestas(comentarioId, offset, limit);
    }

    @PostMapping("/comentarios/{comentarioId}/likes")
    public void darLike(@PathVariable Long comentarioId, @RequestParam Long usuarioId) {
        likeComentarioService.darLike(comentarioId, usuarioId);
    }

    @DeleteMapping("/comentarios/{comentarioId}/likes")
    public void quitarLike(@PathVariable Long comentarioId, @RequestParam Long usuarioId) {
        likeComentarioService.quitarLike(comentarioId, usuarioId);
    }
}
