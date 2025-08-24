package com.therapp.spring.dto;

import java.util.Date;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificacionDTO {
    private Long id;
    private String mensaje;
    private boolean vista;
    private Date fecha;
    private String usuarioLikeUsername;
    private Long usuarioLikeId;
    private Long publicacionId;
    private String preview; 
    private String comentarioContenido;
    private Boolean esSeguimiento;
    private Boolean siguiendo;
}