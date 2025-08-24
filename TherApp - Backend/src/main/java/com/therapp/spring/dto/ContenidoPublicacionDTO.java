package com.therapp.spring.dto;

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
public class ContenidoPublicacionDTO {
    private Long id;
    private String tipo; // Tipo de contenido (imagen o video)
    private String url; // URL del contenido
}
