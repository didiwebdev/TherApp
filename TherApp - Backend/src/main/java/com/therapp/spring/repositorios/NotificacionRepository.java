package com.therapp.spring.repositorios;

import com.therapp.spring.modelo.Notificacion;
import com.therapp.spring.modelo.Publicacion;
import com.therapp.spring.modelo.Usuario;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    List<Notificacion> findByUsuarioIdOrderByFechaDesc(Long usuarioId);
    @Query("SELECT n FROM Notificacion n WHERE n.usuarioLike = :usuarioLike AND n.publicacion = :publicacion")
    Optional<Notificacion> findByUsuarioLikeAndPublicacion(@Param("usuarioLike") Usuario usuarioLike, @Param("publicacion") Publicacion publicacion);

    @Query("SELECT n FROM Notificacion n WHERE n.publicacion = :publicacion AND n.usuarioLike = :usuarioLike")
    List<Notificacion> findByPublicacionAndUsuarioLike(@Param("publicacion") Publicacion publicacion, @Param("usuarioLike") Usuario usuarioLike);

    @Query("SELECT n FROM Notificacion n WHERE n.usuarioLike = :usuarioLike AND n.comentarioId = :comentarioId")
    Optional<Notificacion> findByUsuarioLikeAndComentarioId(@Param("usuarioLike") Usuario usuarioLike, @Param("comentarioId") Long comentarioId);

    @Query("SELECT n FROM Notificacion n WHERE n.usuario = :usuario AND n.usuarioLike = :usuarioLike AND n.esSeguimiento = true")
    Optional<Notificacion> findByUsuarioLikeAndUsuario(@Param("usuario") Usuario usuario, @Param("usuarioLike") Usuario usuarioLike);
}
