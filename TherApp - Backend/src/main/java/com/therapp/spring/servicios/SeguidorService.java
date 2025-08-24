package com.therapp.spring.servicios;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import com.therapp.spring.modelo.Seguidor;
import com.therapp.spring.modelo.Usuario;
import com.therapp.spring.modelo.Notificacion;
import com.therapp.spring.dto.NotificacionDTO;
import com.therapp.spring.repositorios.SeguidorRepository;
import com.therapp.spring.repositorios.UsuarioRepository;
import com.therapp.spring.repositorios.NotificacionRepository;

@Service
public class SeguidorService {

        private final SeguidorRepository seguidorRepository;
        private final UsuarioRepository usuarioRepository;
        private final NotificacionRepository notificacionRepository;
        private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    public SeguidorService(SeguidorRepository seguidorRepository, UsuarioRepository usuarioRepository, NotificacionRepository notificacionRepository, SimpMessagingTemplate messagingTemplate) {
        this.seguidorRepository = seguidorRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionRepository = notificacionRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public void seguirUsuario(Long seguidorId, Long seguidoId) {
        Usuario seguidor = usuarioRepository.findById(seguidorId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario seguidor no encontrado"));
        Usuario seguido = usuarioRepository.findById(seguidoId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario seguido no encontrado"));

        if (seguidorRepository.findByUsuarioSeguidorAndUsuarioSeguido(seguidor, seguido).isPresent()) {
            throw new IllegalStateException("El usuario ya sigue a este usuario");
        }

        Seguidor seguidorEntity = new Seguidor();
        seguidorEntity.setUsuarioSeguidor(seguidor);
        seguidorEntity.setUsuarioSeguido(seguido);
        seguidorEntity.setFechaSeguimiento(new Date());
        seguidorRepository.save(seguidorEntity);

        // NOTI
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(seguido); 
        notificacion.setUsuarioLike(seguidor); 
        notificacion.setMensaje("te ha comenzado a seguir.");
        notificacion.setEsSeguimiento(true);
        notificacionRepository.save(notificacion);

         boolean siguiendo = seguidorRepository.findByUsuarioSeguidorAndUsuarioSeguido(seguido, seguidor).isPresent();


        // WS
        messagingTemplate.convertAndSend("/topic/notificaciones/" + seguido.getId(), new NotificacionDTO(
                notificacion.getId(),
                notificacion.getMensaje(),
                notificacion.isVista(),
                notificacion.getFecha(),
                seguidor.getUsername(),
                seguidor.getId(),
                null, 
                null,
                null,
                notificacion.getEsSeguimiento(),
                siguiendo

        ));
    }

    public void dejarDeSeguirUsuario(Long seguidorId, Long seguidoId) {
        Usuario seguidor = usuarioRepository.findById(seguidorId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario seguidor no encontrado"));
        Usuario seguido = usuarioRepository.findById(seguidoId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario seguido no encontrado"));

        Seguidor seguidorEntity = seguidorRepository.findByUsuarioSeguidorAndUsuarioSeguido(seguidor, seguido)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no sigue a este usuario"));

        seguidorRepository.delete(seguidorEntity);

        notificacionRepository.findByUsuarioLikeAndUsuario(seguido, seguidor).ifPresent(notificacion -> {
            notificacionRepository.delete(notificacion);

            messagingTemplate.convertAndSend("/topic/notificaciones/" + seguido.getId(), "delete:" + notificacion.getId());
        });
    }

    public List<Usuario> obtenerSeguidoresComunes(Long usuarioId, Long buscadoId) {
        List<Usuario> seguidosUsuario = seguidorRepository.findSeguidosByUsuarioId(usuarioId);
        List<Usuario> seguidoresBuscado = seguidorRepository.findSeguidoresByUsuarioId(buscadoId);

        return seguidosUsuario.stream()
                .filter(seguidoresBuscado::contains)
                .collect(Collectors.toList());
    }

    public Boolean estaSiguiendo(Long seguidorId, Long seguidoId) {
        Usuario seguidor = usuarioRepository.findById(seguidorId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario seguidor no encontrado"));
        Usuario seguido = usuarioRepository.findById(seguidoId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario seguido no encontrado"));

        return seguidorRepository.findByUsuarioSeguidorAndUsuarioSeguido(seguidor, seguido).isPresent();
    }
}