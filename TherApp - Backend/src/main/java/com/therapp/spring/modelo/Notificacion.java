package com.therapp.spring.modelo;

import jakarta.persistence.*;
import java.util.Date;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario; // Usuario que recibe la notificación

    @ManyToOne
    @JoinColumn(name = "usuario_like_id", nullable = true)
    private Usuario usuarioLike; // Usuario que dio el like, hizo el comentario o siguió al usuario

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "publicacion_id", nullable = true)
    private Publicacion publicacion; // Publicación asociada

    private String mensaje; // Mensaje principal de la notificación
    private boolean vista = false; // Si la notificación ha sido vista
    private Date fecha = new Date(); // Fecha de la notificación

    @Column(length = 500) // Limitar el tamaño del texto del comentario
    private String comentarioContenido; // Texto del comentario asociado

    private Long comentarioId; // ID del comentario asociado

    private Boolean esSeguimiento;
}
