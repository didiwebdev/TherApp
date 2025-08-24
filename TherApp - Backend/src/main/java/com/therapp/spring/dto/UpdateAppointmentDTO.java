package com.therapp.spring.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@Getter
@Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class UpdateAppointmentDTO {
    private String title;
    private LocalDateTime start;
    private LocalDateTime endTime;
    private String type;
    private List<Long> patientsToAdd;
    private List<Long> patientsToRemove;
}
