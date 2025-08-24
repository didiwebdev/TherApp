package com.therapp.spring.controladores;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.therapp.spring.servicios.MensajeService;
import com.therapp.spring.modelo.Mensaje;
import com.therapp.spring.servicios.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import java.util.*;

@RestController
@RequestMapping("/api/chat-ia")
public class ChatIAController {

    @Value("${ollama.url:http://localhost:11434}")
    private String ollamaUrl;

    private final String SYSTEM_PROMPT = "Eres un asistente de apoyo emocional. Escucha con empatía, responde de forma comprensiva y alentadora, y nunca des diagnósticos médicos ni consejos clínicos. Tu objetivo es acompañar y animar a la persona, ayudándole a expresar sus emociones y a sentirse escuchada.";

    @Autowired
    private MensajeService mensajeService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private UsuarioService usuarioService;

    @PostMapping("/mensaje")
    public ResponseEntity<Map<String, String>> chatIA(@RequestBody Map<String, Object> payload) {
        Long usuarioId = Long.valueOf(payload.get("usuarioId").toString());
        String mensajeUsuario = (String) payload.get("mensaje");
        List<Map<String, String>> historial = (List<Map<String, String>>) payload.getOrDefault("historial", new ArrayList<>());

       
        Long iaId = usuarioService.findByEmail("ia@therapp.com").map(u -> u.getId()).orElse(1L);

        // MENSAJE USUARIO A BD
        Mensaje mensajeUsuarioBD = mensajeService.enviarMensaje(usuarioId, iaId, mensajeUsuario, null);
        if (mensajeUsuarioBD != null) {
            messagingTemplate.convertAndSend("/topic/chat/" + usuarioId, mensajeUsuarioBD);
        }

        // LLAMA A OLLAMA Y OBTIENE LA RESPUESTA
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        messages.addAll(historial);
        messages.add(Map.of("role", "user", "content", mensajeUsuario));

        Map<String, Object> ollamaPayload = new HashMap<>();
        ollamaPayload.put("model", "gemma2:2b");
        ollamaPayload.put("messages", messages);

        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getMessageConverters().stream()
            .filter(c -> c instanceof org.springframework.http.converter.StringHttpMessageConverter)
            .forEach(c -> ((org.springframework.http.converter.StringHttpMessageConverter) c).setDefaultCharset(java.nio.charset.StandardCharsets.UTF_8));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(ollamaPayload, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(ollamaUrl + "/api/chat", request, String.class);

        StringBuilder respuestaCompleta = new StringBuilder();
        String[] lines = response.getBody().split("\n");
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            try {
                Map<String, Object> json = new ObjectMapper().readValue(line, Map.class);
                if (json.containsKey("message")) {
                    Map<String, Object> message = (Map<String, Object>) json.get("message");
                    if (message.containsKey("content")) {
                        respuestaCompleta.append(message.get("content"));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // RESPUESTA DE OLLAMA A BD
        Mensaje mensajeIaBD = mensajeService.enviarMensaje(iaId, usuarioId, respuestaCompleta.toString(), null);
        if (mensajeIaBD != null) {
            messagingTemplate.convertAndSend("/topic/chat/" + usuarioId, mensajeIaBD);
        }

        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.setContentType(MediaType.APPLICATION_JSON);
        responseHeaders.set(HttpHeaders.CONTENT_TYPE, "application/json; charset=UTF-8");
        return ResponseEntity.ok()
            .headers(responseHeaders)
            .body(Map.of("respuesta", respuestaCompleta.toString()));
    }
}
