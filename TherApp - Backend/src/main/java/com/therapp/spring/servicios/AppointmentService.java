package com.therapp.spring.servicios;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.therapp.spring.modelo.Appointment;
import com.therapp.spring.repositorios.AppointmentRepository;

import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {
    @Autowired
    private AppointmentRepository appointmentRepository;

    public List<Appointment> getAppointmentsByTerapeutaId(Long terapeutaId) {
        return appointmentRepository.findByTerapeutaId(terapeutaId);
    }

    public Appointment addAppointment(Long terapeutaId, Appointment appointment) {
        appointment.setTerapeutaId(terapeutaId);
        return appointmentRepository.save(appointment);
    }

    public void deleteAppointment(Long appointmentId) {
        appointmentRepository.deleteById(appointmentId);
    }

    public Optional<Appointment> getAppointmentById(Long appointmentId) {
        return appointmentRepository.findById(appointmentId);
    }

    public Appointment save(Appointment appointment) {
        return appointmentRepository.save(appointment);
    }
}
