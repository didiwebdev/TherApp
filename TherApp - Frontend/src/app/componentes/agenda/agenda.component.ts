import { Component, OnInit } from '@angular/core';
import { CalendarOptions, EventClickArg } from '@fullcalendar/core'; 
import interactionPlugin from '@fullcalendar/interaction'; 
import dayGridPlugin from '@fullcalendar/daygrid'; 
import timeGridPlugin from '@fullcalendar/timegrid'; 
import { TerapeutaService } from '../../services/terapeuta.service';
import * as bootstrap from 'bootstrap';
import { UsuarioService } from '../../services/usuario.service';
import { environment } from '../../environments/environments'; 
import { DatePipe } from '@angular/common';

@Component({
  selector: 'app-agenda',
  templateUrl: './agenda.component.html',
  styleUrls: ['./agenda.component.scss'],
  providers: [DatePipe]
})
export class AgendaComponent implements OnInit {
  apiUrl = environment.apiUrl;

  calendarOptions: CalendarOptions = {
    plugins: [interactionPlugin, dayGridPlugin, timeGridPlugin],
    initialView: 'dayGridMonth',
    editable: true,
    selectable: true,
    events: [],
    dateClick: this.handleDateClick.bind(this),
    eventClick: this.handleEventClick.bind(this),
    eventContent: this.formatEventContent.bind(this),
  };

  selectedDate: string = '';
  appointmentTitle: string = '';
  startTime: string = '';
  endTime: string = '';
  appointmentType: string = 'presencial'; 
  patientUsername: string = ''; 
  matchingPatients: any[] = [];
  selectedPatients: any[] = [];
  selectedAppointment: any = {
    title: '',
    start: '',
    end: '',
    type: '',
    patients: []
  };
  editStartTime: string = '';
  editEndTime: string = '';
  originalPatients: any[] = [];
  upcomingAppointments: any[] = []; 

  constructor(
    private terapeutaService: TerapeutaService,
    private usuarioService: UsuarioService,
    private datePipe: DatePipe 
  ) {}

  formatEventContent(eventInfo: any): { html: string } {
    const startTime = this.datePipe.transform(eventInfo.event.start, 'HH:mm');
    const endTime = this.datePipe.transform(eventInfo.event.end, 'HH:mm');
    const title = eventInfo.event.title;

    return {
      html: `<div>
               <span>${startTime} - ${endTime}</span><br>
               <strong>${title}</strong>
             </div>`
    };
  }

  ngOnInit(): void {
    this.loadAppointments();
  }

  loadAppointments(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    this.terapeutaService.getAppointments(usuarioId).subscribe((appointments) => {
      this.calendarOptions.events = appointments.map((appointment: any) => ({
        id: appointment.id,
        title: appointment.title,
        start: appointment.start,
        end: appointment.endTime,
        color: appointment.type === 'presencial' ? '#28a745' : '#007bff', 
        extendedProps: {
          type: appointment.type,
          patients: appointment.patients,
        },
      }));

      this.upcomingAppointments = appointments
        .filter((appointment: any) => new Date(appointment.start) > new Date()) 
        .sort((a: any, b: any) => new Date(a.start).getTime() - new Date(b.start).getTime());
    });
  }

  handleDateClick(arg: any): void {
    this.selectedDate = arg.dateStr;
    const modalElement = document.getElementById('appointmentModal');
    if (modalElement) {
      const modal = new bootstrap.Modal(modalElement);
      modal.show();
    }
  }

  handleEventClick(arg: EventClickArg): void {
    this.selectedAppointment = {
      id: arg.event.id,
      title: arg.event.title,
      start: arg.event.start,
      end: arg.event.end,
      type: arg.event.extendedProps['type'],
      patients: [] 
    };

    this.terapeutaService.getPacientesDeCita(arg.event.id).subscribe({
      next: (pacientes) => {
        this.selectedAppointment.patients = pacientes;
        const modalElement = document.getElementById('appointmentDetailsModal');
        if (modalElement) {
          const modal = new bootstrap.Modal(modalElement);
          modal.show();
        }
      },
      error: (err) => {
        console.error('Error al obtener los pacientes de la cita:', err);
      }
    });
  }

  onSearchPatient(event: Event): void {
    const input = (event.target as HTMLInputElement).value;
    if (input.length > 0) {
      this.usuarioService.buscarUsuarios(input).subscribe({
        next: (usuarios: any[]) => {
          this.matchingPatients = usuarios;
        },
        error: (err) => {
          console.error('Error al buscar usuarios:', err);
        },
      });
    } else {
      this.matchingPatients = [];
    }
  }

  selectPatient(patient: any, isEditing: boolean = false): void {
    if (isEditing) {
      if (!this.selectedAppointment.patients.some((p: any) => p.id === patient.id)) {
        this.selectedAppointment.patients.push(patient);
      }
    } else {
      if (!this.selectedPatients.some((p: any) => p.id === patient.id)) {
        this.selectedPatients.push(patient);
      }
    }
    this.matchingPatients = [];
    this.patientUsername = '';
  }

  removeSelectedPatient(index: number, isEditing: boolean = false): void {
    if (isEditing) {
      this.selectedAppointment.patients.splice(index, 1);
    } else {
      this.selectedPatients.splice(index, 1);
    }
  }

  addAppointment(): void {
    if (!this.appointmentTitle.trim()) {
      alert('Por favor, introduce un título para la cita.');
      return;
    }

    if (!this.startTime || !this.endTime) {
      alert('Por favor, introduce la hora de inicio y la hora de fin.');
      return;
    }

    if (this.startTime >= this.endTime) {
      alert('La hora de fin debe ser posterior a la hora de inicio.');
      return;
    }

    if (this.selectedPatients.length === 0) {
      alert('Por favor, selecciona al menos un paciente.');
      return;
    }

    const startDateTime = new Date(`${this.selectedDate}T${this.startTime}`);
    const endDateTime = new Date(`${this.selectedDate}T${this.endTime}`);

    const adjustedStart = new Date(startDateTime.getTime() - startDateTime.getTimezoneOffset() * 60000);
    const adjustedEnd = new Date(endDateTime.getTime() - endDateTime.getTimezoneOffset() * 60000);

    const newEvent = {
      title: this.appointmentTitle,
      start: adjustedStart.toISOString(), 
      endTime: adjustedEnd.toISOString(), 
      type: this.appointmentType, 
      patientIds: this.selectedPatients.map((p) => p.id), 
    };

    console.log('Payload enviado al backend:', newEvent);

    const usuarioId = Number(localStorage.getItem('usuarioId'));
    this.terapeutaService.addAppointment(usuarioId, newEvent).subscribe({
      next: () => {
        this.loadAppointments(); 
        this.closeModal();
      },
      error: (err) => {
        console.error('Error al agregar la cita:', err);
        alert('Hubo un error al agregar la cita. Por favor, inténtalo de nuevo.');
      },
    });
  }

  deleteAppointment(appointmentId: string): void {
    if (confirm('¿Estás seguro de que deseas eliminar esta cita? Esta acción no se puede deshacer.')) {
      this.terapeutaService.deleteAppointment(appointmentId).subscribe({
        next: () => {
          this.loadAppointments();
          const modalElement = document.getElementById('appointmentDetailsModal');
          if (modalElement) {
            const modal = bootstrap.Modal.getInstance(modalElement);
            modal?.hide();
          }
          alert('Cita eliminada con éxito.');
        },
        error: (err) => {
          console.error('Error al eliminar la cita:', err);
          alert('Hubo un error al eliminar la cita. Por favor, inténtalo de nuevo.');
        },
      });
    }
  }

  closeModal(): void {
    const modalElement = document.getElementById('appointmentModal');
    if (modalElement) {
      const modal = bootstrap.Modal.getInstance(modalElement);
      modal?.hide();
    }
    this.appointmentTitle = '';
    this.startTime = '';
    this.endTime = '';
    this.appointmentType = 'presencial';
    this.patientUsername = '';
    this.selectedPatients = [];
    this.matchingPatients = [];
  }

  openEditAppointmentModal(): void {
    const modalElement = document.getElementById('editAppointmentModal');
    if (modalElement) {
      const modal = new bootstrap.Modal(modalElement);
      modal.show();

      this.originalPatients = [...this.selectedAppointment.patients];

      this.editStartTime = this.datePipe.transform(this.selectedAppointment.start, 'HH:mm')!;
      this.editEndTime = this.datePipe.transform(this.selectedAppointment.end, 'HH:mm')!;
    }
  }

  updateAppointment(): void {
    if (!this.selectedAppointment.title.trim()) {
      alert('Por favor, introduce un título para la cita.');
      return;
    }

    if (!this.editStartTime || !this.editEndTime) {
      alert('Por favor, introduce la hora de inicio y la hora de fin.');
      return;
    }

    if (this.editStartTime >= this.editEndTime) {
      alert('La hora de fin debe ser posterior a la hora de inicio.');
      return;
    }

    const startDate = typeof this.selectedAppointment.start === 'string'
      ? this.selectedAppointment.start
      : this.selectedAppointment.start.toISOString();

    const startDateTime = new Date(`${startDate.split('T')[0]}T${this.editStartTime}`);
    const endDateTime = new Date(`${startDate.split('T')[0]}T${this.editEndTime}`);

    const currentPatientIds = this.selectedAppointment.patients.map((p: any) => p.id);
    const originalPatientIds = this.originalPatients.map((p: any) => p.id);

    const patientsToAdd = currentPatientIds.filter((id: number) => !originalPatientIds.includes(id));
    const patientsToRemove = originalPatientIds.filter((id: number) => !currentPatientIds.includes(id));

    const updatedAppointment = {
      title: this.selectedAppointment.title,
      start: startDateTime.toISOString(),
      endTime: endDateTime.toISOString(),
      type: this.selectedAppointment.type,
      patientsToAdd: patientsToAdd,
      patientsToRemove: patientsToRemove
    };

    console.log('Payload enviado al backend:', updatedAppointment);

    this.terapeutaService.updateAppointment(this.selectedAppointment.id, updatedAppointment).subscribe({
      next: () => {
        this.loadAppointments(); 
        const modalElement = document.getElementById('editAppointmentModal');
        if (modalElement) {
          const modal = bootstrap.Modal.getInstance(modalElement);
          modal?.hide();
        }
      },
      error: (err) => {
        console.error('Error al actualizar la cita:', err);
        alert('Hubo un error al actualizar la cita. Por favor, inténtalo de nuevo.');
      },
    });
  }

  openAppointmentDetails(appointment: any): void {
    this.selectedAppointment = {
      id: appointment.id,
      title: appointment.title,
      start: appointment.start,
      end: appointment.endTime,
      type: appointment.type,
      patients: [] 
    };

    this.terapeutaService.getPacientesDeCita(appointment.id).subscribe({
      next: (pacientes) => {
        this.selectedAppointment.patients = pacientes;
        const modalElement = document.getElementById('appointmentDetailsModal');
        if (modalElement) {
          const modal = new bootstrap.Modal(modalElement);
          modal.show();
        }
      },
      error: (err) => {
        console.error('Error al obtener los pacientes de la cita:', err);
      }
    });
  }
}
