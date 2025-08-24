package com.therapp.spring.controladores;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import com.therapp.spring.dto.MensajeDTO;
import com.therapp.spring.modelo.Mensaje;
import com.therapp.spring.modelo.MultimediaMensaje;
import com.therapp.spring.modelo.Usuario;
import com.therapp.spring.servicios.MensajeService;
import com.therapp.spring.servicios.MultimediaMensajeService;

@RestController
@RequestMapping("/api/messages")
public class MensajeController {

    @Autowired
    private MensajeService mensajeService;

    @Autowired
    private MultimediaMensajeService multimediaMensajeService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // GET: listar mensajes entre 2 usuarios
    @GetMapping("/chat/{id1}/{id2}")
    public ResponseEntity<List<MensajeDTO>> obtenerChat(@PathVariable Long id1, @PathVariable Long id2) {
        List<MensajeDTO> mensajes = mensajeService.obtenerChat(id1, id2, true);
        return ResponseEntity.ok(mensajes);
    }

    @GetMapping("/sinLeer/{id1}/{id2}")
    public ResponseEntity<Long> obtenerMensajesSinLeer(@PathVariable Long id1, @PathVariable Long id2) {
        List<MensajeDTO> mensajes = mensajeService.obtenerChat(id1, id2, false);
        Long cantidad = (long) 0;

        for (MensajeDTO mensajeDTO : mensajes) {
            if (mensajeDTO.getVisto() == false && mensajeDTO.getReceptorId() == id1) {
                cantidad++;
            }
        }
        
        System.out.println(id2);
        System.out.println(cantidad);

        return ResponseEntity.ok(cantidad);
    }

    // POST: enviar mensaje de id1 -> id2
    @PostMapping(value = "/chat/{id1}/{id2}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> enviarMensaje(
        @PathVariable("id1") Long id1,
        @PathVariable("id2") Long id2,
        @RequestParam(value = "contenido", required = false) String contenido,
        @RequestParam(value = "archivo", required = false) MultipartFile archivo) {

        try {
            // Guardar el mensaje en la base de datos
            Mensaje nuevoMensaje = mensajeService.enviarMensaje(id1, id2, contenido, null);

            if (nuevoMensaje == null) {
                return ResponseEntity.status(500).body("Error al crear el mensaje");
            }

            // Si hay un archivo, guardarlo
            if (archivo != null && !archivo.isEmpty()) {
                MultimediaMensaje multimediaMensaje = multimediaMensajeService.saveFile(archivo, nuevoMensaje.getId());
                nuevoMensaje.setArchivoUrl(multimediaMensaje.getUrl());
                mensajeService.save(nuevoMensaje);
            }

            // Convertir el mensaje a DTO
            MensajeDTO mensajeDTO = new MensajeDTO(
                nuevoMensaje.getId(),
                nuevoMensaje.getContenido(),
                nuevoMensaje.getFechaEnvio(),
                nuevoMensaje.getVisto(),
                nuevoMensaje.getEmisor().getId(),
                nuevoMensaje.getEmisor().getNombre(),
                nuevoMensaje.getReceptor().getId(),
                nuevoMensaje.getReceptor().getNombre(),
                nuevoMensaje.getArchivoUrl()
            );

            messagingTemplate.convertAndSend("/topic/chat/" + id2, mensajeDTO);

            // Enviar actualización de contador
            int sinLeer = mensajeService.obtenerMensajesSinLeer(id2, id1);
            messagingTemplate.convertAndSend("/topic/chat-contador/" + id2, 
                Map.of("usuarioId", id1, "cantidad", sinLeer)
            );

            return ResponseEntity.ok(mensajeDTO);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error al procesar el mensaje: " + e.getMessage());
        }
    }

    @PostMapping("/enviar")
    public ResponseEntity<?> enviarMensaje(@RequestBody MensajeDTO mensajeDTO) {
        Long receptorId = mensajeDTO.getReceptorId();
        messagingTemplate.convertAndSend("/topic/chat/" + receptorId, mensajeDTO);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/marcar-visto/{mensajeId}")
    public ResponseEntity<?> marcarMensajeComoVisto(@PathVariable Long mensajeId) {
        mensajeService.marcarMensajeComoVisto(mensajeId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/conversacion")
    public ResponseEntity<List<Mensaje>> obtenerMensajes(
            @RequestParam(name = "usuarioId") Long usuarioId,
            @RequestParam(name = "receptorId") Long receptorId) {
        
        List<Mensaje> mensajes = mensajeService.obtenerMensajes(usuarioId, receptorId);
        return ResponseEntity.ok(mensajes);
    }

    @CrossOrigin(origins = "http://localhost:4200")
    @GetMapping("/conversaciones/{usuarioId}")
    public ResponseEntity<List<Usuario>> obtenerConversaciones(@PathVariable Long usuarioId) {
        List<Usuario> conversaciones = mensajeService.obtenerConversaciones(usuarioId);
        return ResponseEntity.ok(conversaciones);
    }
}