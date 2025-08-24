package com.therapp.spring.repositorios;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.therapp.spring.modelo.Publicacion;
import com.therapp.spring.modelo.UsuarioPublicacion;

public interface PublicacionRepository extends JpaRepository<Publicacion, Long> {

    @Query("SELECT p FROM Publicacion p JOIN p.usuarios u WHERE u IN :usuarios")
    List<Publicacion> findByUsuarios(@Param("usuarios") List<UsuarioPublicacion> usuarios);

    @Query("SELECT p FROM Publicacion p JOIN p.usuarios u WHERE u.usuario.id = :usuarioId ORDER BY p.fechaPublicacion DESC")
    List<Publicacion> findPublicacionesPorUsuarioOrdenadas(@Param("usuarioId") Long usuarioId);
}
