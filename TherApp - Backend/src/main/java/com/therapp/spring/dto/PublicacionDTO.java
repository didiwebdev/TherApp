package com.therapp.spring.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
public class PublicacionDTO {
    private Long id;
    private String texto;
    private LocalDateTime fechaPublicacion;
    private String username; 
    private String fotoPerfil; 
    private int likes; 
    private boolean liked; 
    private int numeroComentarios; 
    @Builder.Default
    private List<ContenidoPublicacionDTO> contenidos = new ArrayList<>();
    @Builder.Default
    private List<ComentarioDTO> comentarios = new ArrayList<>();
}
