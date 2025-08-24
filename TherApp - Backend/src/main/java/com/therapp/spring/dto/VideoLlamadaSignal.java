package com.therapp.spring.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoLlamadaSignal {
    private Long fromUserId;
    private Long toUserId;
    private String type; // "call", "offer", "answer", "ice-candidate", "reject", "end"
    private String data;

}