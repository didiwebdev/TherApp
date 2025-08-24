package com.therapp.spring.repositorios;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.therapp.spring.modelo.ComentarioPublicacion;
import com.therapp.spring.modelo.Publicacion;

public interface ComentarioPublicacionRepository extends JpaRepository<ComentarioPublicacion, Long> {
    List<ComentarioPublicacion> findByPublicacion(Publicacion publicacion);
    int countByPublicacion(Publicacion publicacion);
    
    @Query("SELECT c FROM ComentarioPublicacion c WHERE c.comentarioPadre = :comentarioPadre ORDER BY c.fecha ASC")
    List<ComentarioPublicacion> findRespuestasByComentarioPadre(@Param("comentarioPadre") ComentarioPublicacion comentarioPadre, Pageable pageable);
}
