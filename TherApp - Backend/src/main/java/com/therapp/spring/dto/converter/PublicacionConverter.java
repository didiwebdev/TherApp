package com.therapp.spring.dto.converter;

import org.springframework.stereotype.Component;

import com.therapp.spring.dto.ContenidoPublicacionDTO;
import com.therapp.spring.dto.PublicacionDTO;
import com.therapp.spring.modelo.Publicacion;
import com.therapp.spring.repositorios.LikePublicacionRepository;
import com.therapp.spring.repositorios.ComentarioPublicacionRepository;

@Component
public class PublicacionConverter {

    private final LikePublicacionRepository likePublicacionRepository;
    private final ComentarioPublicacionRepository comentarioPublicacionRepository;

    public PublicacionConverter(LikePublicacionRepository likePublicacionRepository, 
                                ComentarioPublicacionRepository comentarioPublicacionRepository) {
        this.likePublicacionRepository = likePublicacionRepository;
        this.comentarioPublicacionRepository = comentarioPublicacionRepository;
    }

    public PublicacionDTO mapearADTO(Publicacion publicacion) {
    return PublicacionDTO.builder()
        .id(publicacion.getId())
        .texto(publicacion.getTexto())
        .fechaPublicacion(publicacion.getFechaPublicacion())
        .username(publicacion.getUsuarios().get(0).getUsuario().getUsername()) 
        .fotoPerfil("http://localhost:5000/api/multimedia/files/" + publicacion.getUsuarios().get(0).getUsuario().getFotoPerfil())
        .likes(likePublicacionRepository.countByPublicacion(publicacion))
        .liked(likePublicacionRepository.existsByUsuarioAndPublicacion(publicacion.getUsuarios().get(0).getUsuario(), publicacion))
        .numeroComentarios(comentarioPublicacionRepository.countByPublicacion(publicacion))
        .contenidos(publicacion.getContenidos().stream()
            .map(contenido -> new ContenidoPublicacionDTO(
                contenido.getId(),
                contenido.getTipo(),
                "http://localhost:5000/api/multimedia/files/" + contenido.getUrl()
            ))
            .toList())
        .build();
}

}
