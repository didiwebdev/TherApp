package com.therapp.spring.controladores;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.therapp.spring.dto.VideoLlamadaSignal;

@Controller
public class VideoLlamadaController {

    private final SimpMessagingTemplate messagingTemplate;

    public VideoLlamadaController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/videocall.signal")
    public void handleSignal(@Payload VideoLlamadaSignal signal) {
        System.out.println("Señal de videollamada recibida: " + signal); 
        messagingTemplate.convertAndSend("/topic/videocall/" + signal.getToUserId(), signal);
    }
}
