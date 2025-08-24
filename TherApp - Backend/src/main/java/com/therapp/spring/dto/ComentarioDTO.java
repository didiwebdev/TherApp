package com.therapp.spring.dto;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComentarioDTO {
    private Long id;
    private String contenido; // Texto del comentario
    private Date fecha; // Fecha del comentario
    private String username; // Nombre de usuario del autor del comentario
    private String fotoPerfil; // Foto de perfil del autor del comentario
    private int likes; // Número total de likes del comentario
    private boolean liked; // Si el usuario actual dio like al comentario
    private int totalRespuestas; // Número total de respuestas
    @Builder.Default
    private List<ComentarioDTO> respuestas = new ArrayList<>();
}
