package com.therapp.spring.controladores;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.therapp.spring.dto.TerapeutaMostrarDTO;
import com.therapp.spring.dto.UpdateAppointmentDTO;
import com.therapp.spring.modelo.Terapeuta;
import com.therapp.spring.modelo.Usuario;
import com.therapp.spring.servicios.TerapeutaService;
import com.therapp.spring.servicios.UsuarioService;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import com.therapp.spring.servicios.AppointmentService;
import com.therapp.spring.modelo.Appointment;


@CrossOrigin(origins = "http://localhost:4200") // Permite solicitudes desde Angular
@RestController
@RequestMapping("/api/terapeutas")
@Tag(name = "Terapeutas") // Anotación para detectar el tag de terapeutas
public class 
TerapeutaController {

    private final TerapeutaService terapeutaService;
    private final UsuarioService usuarioService;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    public TerapeutaController(TerapeutaService terapeutaService, UsuarioService usuarioService) {
        this.terapeutaService = terapeutaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<Terapeuta> getAllTerapeutas() {
        return terapeutaService.findAll();
    }

    @GetMapping("/{id}")
    public Optional<Terapeuta> getTerapeutaById(@PathVariable Long id) {
        return terapeutaService.findById(id);
    }
    @PostMapping
    public Terapeuta addTerapeuta(@RequestBody Terapeuta terapeuta) {
        Usuario usuario = usuarioService.findById(terapeuta.getUsuario().getId())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        terapeuta.setUsuario(usuario);
        return terapeutaService.save(terapeuta);
    }
    @DeleteMapping("/{id}")
    public void borrarTerapeuta(@PathVariable Long id) {
        terapeutaService.deleteById(id);
    }

    @GetMapping("/terapeutas")
    public List<TerapeutaMostrarDTO> getTerapeutasDTO() {
        List<Terapeuta> terapeutas = getAllTerapeutas();
        List<TerapeutaMostrarDTO> terapeutasParaPasar = new ArrayList<>();

        for(int i =0; i < terapeutas.size(); i++){
            terapeutasParaPasar.add(new TerapeutaMostrarDTO(terapeutas.get(i)));
        }
        return terapeutasParaPasar;
    }

    @PostMapping("/cambiarPremium")
    public void cambiarPremium(@RequestBody String email){
        Optional<Usuario> u = usuarioService.findByEmail(email);
        u.ifPresent(usuario -> {
                Optional<Terapeuta> t = terapeutaService.findByUsuario(usuario);
                t.ifPresent(terapeuta -> {
                    if(terapeuta.isPremium()){
                        terapeuta.setPremium(false);
                    }
                    else{
                        terapeuta.setPremium(true);
                    }
                    terapeutaService.save(terapeuta);
                });
        });
    }

    @PostMapping("/hacerpremium")
    public void hacerPremium(@RequestBody String email){
        Optional<Usuario> u = usuarioService.findByEmail(email);
        u.ifPresent(usuario -> {
            Optional<Terapeuta> t = terapeutaService.findByUsuario(usuario);
            t.ifPresent(terapeuta -> {
                terapeuta.setPremium(true);
                terapeutaService.save(terapeuta);
            });
        });
    }
    
    @PostMapping("/cancelarPremium")
    public void cancelarPremium(@RequestBody String email) {
        Optional<Usuario> u = usuarioService.findByEmail(email);
        u.ifPresent(usuario -> {
            Optional<Terapeuta> t = terapeutaService.findByUsuario(usuario);
            t.ifPresent(terapeuta -> {
                terapeuta.setPremium(false);
                terapeutaService.save(terapeuta);
            });
        });
    }

    @GetMapping("/esPremium/{usuarioId}")
    public ResponseEntity<Boolean> esPremium(@PathVariable Long usuarioId) {
        Optional<Usuario> usuario = usuarioService.findById(usuarioId);
        if (usuario.isPresent()) {
            Optional<Terapeuta> terapeuta = terapeutaService.findByUsuario(usuario.get());
            if (terapeuta.isPresent()) {
                return ResponseEntity.ok(terapeuta.get().isPremium());
            }
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(false);
    }

    @DeleteMapping("/eliminar/{usuarioId}")
    public ResponseEntity<Void> eliminarTerapeuta(@PathVariable Long usuarioId) {
        Optional<Usuario> usuario = usuarioService.findById(usuarioId);
        if (usuario.isPresent()) {
            terapeutaService.deleteByUsuarioId(usuarioId);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    @GetMapping("/{usuarioId}/appointments")
    public List<Appointment> getAppointments(@PathVariable Long usuarioId) {
        return appointmentService.getAppointmentsByTerapeutaId(usuarioId);
    }

    @PostMapping("/{usuarioId}/appointments")
    public Appointment addAppointment(@PathVariable Long usuarioId, @RequestBody Appointment appointment) {
        if (appointment.getTitle() == null || appointment.getStart() == null || appointment.getEndTime() == null || appointment.getPatientIds() == null || appointment.getPatientIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing required fields");
        }

        appointment.setTerapeutaId(usuarioId); // Assign the therapist ID
        return appointmentService.addAppointment(usuarioId, appointment);
    }

    @DeleteMapping("/appointments/{appointmentId}")
    public void deleteAppointment(@PathVariable Long appointmentId) {
        appointmentService.deleteAppointment(appointmentId);
    }

    @GetMapping("/appointments/{appointmentId}/pacientes")
    public ResponseEntity<List<Usuario>> getPacientesDeCita(@PathVariable Long appointmentId) {
        Appointment appointment = appointmentService.getAppointmentById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));

        List<Usuario> pacientes = usuarioService.findAllByIds(appointment.getPatientIds());
        return ResponseEntity.ok(pacientes);
    }

    @PatchMapping("/appointments/{appointmentId}/add-patients")
    public ResponseEntity<Appointment> addPatientsToAppointment(@PathVariable Long appointmentId, @RequestBody List<Long> patientIds) {
        Appointment appointment = appointmentService.getAppointmentById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));

        // Añadir los nuevos pacientes evitando duplicados
        List<Long> updatedPatientIds = new ArrayList<>(appointment.getPatientIds());
        for (Long patientId : patientIds) {
            if (!updatedPatientIds.contains(patientId)) {
                updatedPatientIds.add(patientId);
            }
        }
        appointment.setPatientIds(updatedPatientIds);
        Appointment updatedAppointment = appointmentService.save(appointment);

        return ResponseEntity.ok(updatedAppointment);
    }

    @PatchMapping("/appointments/{appointmentId}/remove-patients")
    public ResponseEntity<Appointment> removePatientsFromAppointment(@PathVariable Long appointmentId, @RequestBody List<Long> patientIds) {
        Appointment appointment = appointmentService.getAppointmentById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));

        // Eliminar los pacientes especificados
        List<Long> updatedPatientIds = new ArrayList<>(appointment.getPatientIds());
        updatedPatientIds.removeAll(patientIds);
        appointment.setPatientIds(updatedPatientIds);
        Appointment updatedAppointment = appointmentService.save(appointment);

        return ResponseEntity.ok(updatedAppointment);
    }

    @PatchMapping("/appointments/{appointmentId}")
    public ResponseEntity<Appointment> updateAppointment(
            @PathVariable Long appointmentId,
            @RequestBody UpdateAppointmentDTO updateAppointmentDTO) {

        // Buscar la cita existente
        Appointment appointment = appointmentService.getAppointmentById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));

        // Actualizar los datos de la cita si se proporcionan
        if (updateAppointmentDTO.getTitle() != null) {
            appointment.setTitle(updateAppointmentDTO.getTitle());
        }
        if (updateAppointmentDTO.getStart() != null) {
            appointment.setStart(updateAppointmentDTO.getStart());
        }
        if (updateAppointmentDTO.getEndTime() != null) {
            appointment.setEndTime(updateAppointmentDTO.getEndTime());
        }
        if (updateAppointmentDTO.getType() != null) {
            appointment.setType(updateAppointmentDTO.getType());
        }

        // Gestionar los pacientes a añadir
        if (updateAppointmentDTO.getPatientsToAdd() != null) {
            List<Long> updatedPatientIds = new ArrayList<>(appointment.getPatientIds());
            for (Long patientId : updateAppointmentDTO.getPatientsToAdd()) {
                if (!updatedPatientIds.contains(patientId)) {
                    updatedPatientIds.add(patientId);
                }
            }
            appointment.setPatientIds(updatedPatientIds);
        }

        // Gestionar los pacientes a eliminar
        if (updateAppointmentDTO.getPatientsToRemove() != null) {
            List<Long> updatedPatientIds = new ArrayList<>(appointment.getPatientIds());
            updatedPatientIds.removeAll(updateAppointmentDTO.getPatientsToRemove());
            appointment.setPatientIds(updatedPatientIds);
        }

        // Guardar los cambios
        Appointment updatedAppointment = appointmentService.save(appointment);

        return ResponseEntity.ok(updatedAppointment);
    }
}

