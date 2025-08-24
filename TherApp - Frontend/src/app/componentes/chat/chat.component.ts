import { Component, Input, OnChanges, OnInit, SimpleChanges, ViewChild, ElementRef, AfterViewInit, ViewChildren, QueryList } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ChatService } from '../../services/chat.service';
import { UsuarioService } from '../../services/usuario.service';
import { EstadoService } from '../../services/estado.service';
import { environment } from '../../environments/environments';
import { HttpClient } from '@angular/common/http';

@Component({
  selector: 'app-chat',
  templateUrl: './chat.component.html',
  styleUrls: ['./chat.component.scss']
})
export class  ChatComponent implements OnInit, OnChanges, AfterViewInit {
  @Input() usuarioId!: number;
  @Input() receptorId!: number;
  @Input() nombreReceptor?: string;
  @Input() fotoReceptor?: string;
  mensajes: any[] = [];
  nuevoMensaje: string = '';
  archivoSeleccionado?: File;
  roomId: string = '';
  apiUrl = environment.apiUrl;

  videoLlamadaActiva = false;
  localStream?: MediaStream;
  remoteStream?: MediaStream;
  peerConnection?: RTCPeerConnection;
  videocallPopup = false;
  videocallSignalData: any = null;

  camaraActiva: boolean = true;
  microfonoActivo: boolean = true;

  @ViewChild('mensajesContainer') mensajesContainer!: ElementRef;
  @ViewChildren('mensajeRef') mensajeRefs!: QueryList<ElementRef>;

  pendingCandidates: RTCIceCandidate[] = [];

  iaId: number | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private chatService: ChatService,
    private userService: UsuarioService,
    private estado: EstadoService,
    private http: HttpClient 
  ) {}

  ngOnInit(): void {
    this.usuarioId = Number(localStorage.getItem('usuarioId')) || 0;
    this.userService.getIdIA().subscribe({
      next: (id: number) => {
        this.iaId = id;
        if (this.usuarioId > 0) {
          this.chatService.joinUserChannel(this.usuarioId).subscribe({
            next: (mensaje) => {
              // Solo agregar el mensaje si corresponde al chat abierto
              if (
                (mensaje.emisorId === this.receptorId && mensaje.receptorId === this.usuarioId) ||
                (mensaje.emisorId === this.usuarioId && mensaje.receptorId === this.receptorId)
              ) {
                const mensajeMapeado = {
                  ...mensaje,
                  emisor: { id: mensaje.emisorId, nombre: mensaje.emisorNombre },
                  receptor: { id: mensaje.receptorId, nombre: mensaje.receptorNombre }
                };
                this.mensajes.push(mensajeMapeado);

                // Si el mensaje es del usuario con el que estoy chateando, márcalo como visto
                if (mensaje.emisorId === this.receptorId) {
                  this.http.post(`${this.chatService.apiUrl}/marcar-visto/${mensaje.id}`, {}).subscribe();
                  mensajeMapeado.visto = true;
                }

                this.scrollToBottom();
              }
            },
            error: (error) => {
              console.error('Error al suscribirse al WebSocket:', error);
            }
          });
          this.cargarMensajes();
        }
  
        this.chatService.listenVideoCall(this.usuarioId).subscribe(signal => {
          this.handleVideoCallSignal(signal);
        });
      },
      error: () => {
        // Manejar error si no se encuentra la IA
        this.iaId = null;
      }
    });
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['receptorId'] && changes['receptorId'].currentValue > 0) {
      this.cargarMensajes();
    }
  }

  ngAfterViewInit(): void {
    this.scrollToBottom();
  }

  cargarMensajes(): void {
    if (this.usuarioId > 0 && this.receptorId > 0) {
      this.chatService.obtenerMensajes(this.usuarioId, this.receptorId).subscribe({
        next: (data) => {
          this.mensajes = Array.isArray(data) ? data.map(mensaje => ({
            ...mensaje,
            emisor: { id: mensaje.emisorId, nombre: mensaje.emisorNombre },
            receptor: { id: mensaje.receptorId, nombre: mensaje.receptorNombre }
          })) : [];
          setTimeout(() => this.scrollToRelevantMessage(), 100);
        },
        error: (error: any) => {
          console.error('🚨 Error al cargar los mensajes:', error);
        }
      });
    }
  }

  enviarMensaje(): void {
    if (this.receptorId === this.iaId) { // Usar el id dinámico
      const historial = this.mensajes.map(m => ({
        role: m.emisor?.id === this.usuarioId ? 'user' : 'assistant',
        content: m.contenido
      }));
  
      const mensajeParaEnviar = this.nuevoMensaje;
  
      this.mensajes.push({
        emisor: { id: this.usuarioId, nombre: 'Tú' },
        contenido: mensajeParaEnviar
      });
      this.nuevoMensaje = '';
  
  
      // PENSANDO
      this.mensajes.push({
        emisor: { id: this.iaId, nombre: 'Asistente IA' },
        contenido: '...',
        typing: true
      });
  
      this.http.post<any>(`${this.apiUrl}/chat-ia/mensaje`, {
        usuarioId: this.usuarioId,
        mensaje: mensajeParaEnviar,
        historial
      }).subscribe({
        next: (res) => {
          // QUITA LOS TRES PUNTITOS
          this.mensajes = this.mensajes.filter(m => !m.typing);
       
          // MUESTRA EL MENSAJE
          this.mensajes.push({
            emisor: { id: this.iaId, nombre: 'Asistente IA' },
            contenido: res.respuesta
          });
          this.scrollToBottom();
        },
        error: (error) => {
          this.mensajes = this.mensajes.filter(m => !m.typing);
          console.error('Error en chat IA:', error);}
      });
    } else {
      // ...código normal para usuarios...
      if ((this.nuevoMensaje.trim() || this.archivoSeleccionado) && this.usuarioId > 0 && this.receptorId > 0) {
        if (this.receptorId === -1) {
          // Chat con IA
          const historial = this.mensajes.map(m => ({
            role: m.emisor?.id === this.usuarioId ? 'user' : 'assistant',
            content: m.contenido
          }));
          this.http.post<any>(`${this.apiUrl}/chat-ia/mensaje`, {
            mensaje: this.nuevoMensaje,
            historial
          }).subscribe({
            next: (res) => {
              this.mensajes.push({
                emisor: { id: this.usuarioId, nombre: 'Tú' },
                contenido: this.nuevoMensaje
              });
              this.mensajes.push({
                emisor: { id: -1, nombre: 'Asistente IA' },
                contenido: res.respuesta
              });
              this.nuevoMensaje = '';
              this.scrollToBottom();
            },
            error: (error) => {
              console.error('Error en chat IA:', error);
            }
          });
        } else {
          // ...código normal...
          this.chatService.enviarMensaje(this.usuarioId, this.receptorId, this.nuevoMensaje, this.archivoSeleccionado).subscribe({
            next: (mensajeEnviado) => {
              mensajeEnviado.emisor = { id: this.usuarioId, nombre: 'Tú' };
              this.chatService.sendMessage(this.roomId, mensajeEnviado);
              this.mensajes.push(mensajeEnviado);
              this.nuevoMensaje = '';
              this.archivoSeleccionado = undefined;
              this.scrollToBottom();
            },
            error: (error) => {
              console.error('🚨 Error al enviar el mensaje:', error);
            }
          });
        }
      }
    }
  }

  seleccionarArchivo(event: any): void {
    if (event.target.files.length > 0) {
      this.archivoSeleccionado = event.target.files[0];
    }
  }

  cerrarChat(): void {
    const header = document.querySelector('.header-chat');
    const mensajes = document.querySelector('.mensajes');
    if (header && mensajes) {
      header.classList.add('closing');
      mensajes.classList.add('closing');
    }
    setTimeout(() => {
      this.router.navigate(['/chat']);
    }, 500);
  }

  scrollToRelevantMessage(): void {
    if (!this.mensajes.length) return;

    // Si el último mensaje es tuyo, scroll al final
    const lastMsg = this.mensajes[this.mensajes.length - 1];
    if (lastMsg.emisor.id === this.usuarioId) {
      this.scrollToBottom();
      return;
    }

    // Buscar el primer mensaje no leído dirigido a ti
    const idx = this.mensajes.findIndex(
      m => m.receptor.id === this.usuarioId && !m.visto
    );
    if (idx !== -1 && this.mensajeRefs && this.mensajeRefs.toArray()[idx]) {
      this.mensajeRefs.toArray()[idx].nativeElement.scrollIntoView({ behavior: 'smooth', block: 'center' });
    } else {
      this.scrollToBottom();
    }
  }

  scrollToBottom(): void {
    setTimeout(() => {
      if (this.mensajesContainer) {
        this.mensajesContainer.nativeElement.scrollTop = this.mensajesContainer.nativeElement.scrollHeight;
      }
    }, 100);
  }

  iniciarVideollamada() {
    this.chatService.sendVideoCallSignal({
      fromUserId: this.usuarioId,
      toUserId: this.receptorId,
      type: 'call',
      nombreEmisor: this.userService.getNombreUsuario() // O como obtengas el nombre
    });
    // Agrega aviso para el emisor
    this.mensajes.push({
      tipo: 'videollamada',
      emisorId: this.usuarioId,
      receptorId: this.receptorId,
      soyEmisor: true,
      estado: 'pendiente'
    });
    this.scrollToBottom();
  }

  handleVideoCallSignal(signal: any) {
    if (signal.type === 'call') {
      // Evitar duplicados: solo agregar si no hay ya una videollamada pendiente entre estos usuarios
      const yaExiste = this.mensajes.some(
        m => m.tipo === 'videollamada' &&
             m.emisorId === signal.fromUserId &&
             m.receptorId === signal.toUserId &&
             m.estado === 'pendiente'
      );
      this.videocallSignalData = signal; // <-- Siempre asigna aquí
      if (!yaExiste) {
        this.mensajes.push({
          tipo: 'videollamada',
          emisorId: signal.fromUserId,
          receptorId: signal.toUserId,
          soyEmisor: false,
          nombreEmisor: signal.nombreEmisor || 'Usuario',
          estado: 'pendiente'
        });
        this.scrollToBottom();
      }
    } else if (signal.type === 'reject' || signal.type === 'end') {
      // Cambia el estado del mensaje de videollamada a 'finalizada' y marca que colgó el otro
      this.mensajes = this.mensajes.map(m =>
        m.tipo === 'videollamada' && m.estado === 'pendiente'
          ? { ...m, estado: 'finalizada', finalizadaPor: 'otro' }
          : m
      );
      this.videoLlamadaActiva = false;
      this.videocallPopup = false;
      this.scrollToBottom();
    } else if (signal.type === 'offer') {
      // Recibir offer, crear peer, responder con answer
      this.startPeerConnection(false, signal.data);
    } else if (signal.type === 'answer') {
      // Recibir answer, completar handshake
      this.peerConnection?.setRemoteDescription(new RTCSessionDescription(JSON.parse(signal.data))).then(() => {
        // Añadir ICE candidates pendientes
        this.pendingCandidates.forEach(candidate => {
          this.peerConnection?.addIceCandidate(candidate);
        });
        this.pendingCandidates = [];
      });
    } else if (signal.type === 'ice-candidate') {
      const candidate = new RTCIceCandidate(JSON.parse(signal.data));
      if (this.peerConnection?.remoteDescription && this.peerConnection.remoteDescription.type) {
        this.peerConnection.addIceCandidate(candidate);
      } else {
        this.pendingCandidates.push(candidate);
      }
    }
  }

  aceptarVideollamada() {
    this.videocallPopup = false;
    if (!this.videocallSignalData) {
      console.error('No hay datos de señal de videollamada');
      return;
    }
    this.startPeerConnection(true, undefined, this.videocallSignalData);
  }

  rechazarVideollamada() {
    this.chatService.sendVideoCallSignal({
      fromUserId: this.usuarioId,
      toUserId: this.videocallSignalData.fromUserId,
      type: 'reject'
    });
    // Cambia el estado del mensaje de videollamada a 'finalizada' y marca quién colgó
    this.mensajes = this.mensajes.map(m =>
      m.tipo === 'videollamada' && m.estado === 'pendiente'
        ? { ...m, estado: 'finalizada', finalizadaPor: 'yo' }
        : m
    );
    this.videocallPopup = false;
  }

  async startPeerConnection(isCaller: boolean, remoteOffer?: string, signalData?: any) {
    this.videoLlamadaActiva = true;
    this.localStream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });
    this.peerConnection = new RTCPeerConnection();

    this.localStream.getTracks().forEach(track => {
      this.peerConnection!.addTrack(track, this.localStream!);
    });

    this.peerConnection.ontrack = (event) => {
      this.remoteStream = event.streams[0];
      // Mostrar en el video remoto
    };

    this.peerConnection.onicecandidate = (event) => {
      if (event.candidate) {
        this.chatService.sendVideoCallSignal({
          fromUserId: this.usuarioId,
          toUserId: this.receptorId,
          type: 'ice-candidate',
          data: JSON.stringify(event.candidate)
        });
      }
    };

    if (isCaller) {
      const offer = await this.peerConnection.createOffer();
      await this.peerConnection.setLocalDescription(offer);
      this.chatService.sendVideoCallSignal({
        fromUserId: this.usuarioId,
        toUserId: this.receptorId,
        type: 'offer',
        data: JSON.stringify(offer)
      });
    } else if (remoteOffer) {
      await this.peerConnection.setRemoteDescription(new RTCSessionDescription(JSON.parse(remoteOffer)));
      // Añadir ICE candidates pendientes
      this.pendingCandidates.forEach(candidate => {
        this.peerConnection?.addIceCandidate(candidate);
      });
      this.pendingCandidates = [];
      const answer = await this.peerConnection.createAnswer();
      await this.peerConnection.setLocalDescription(answer);
      this.chatService.sendVideoCallSignal({
        fromUserId: this.usuarioId,
        toUserId: signalData?.fromUserId ?? this.videocallSignalData?.fromUserId,
        type: 'answer',
        data: JSON.stringify(answer)
      });
    }
  }

  finalizarVideollamada() {
    // Si eres el emisor y la llamada está pendiente, envía señal de fin
    if (this.videocallSignalData && this.videocallSignalData.type === 'call') {
      this.chatService.sendVideoCallSignal({
        fromUserId: this.usuarioId,
        toUserId: this.receptorId,
        type: 'end'
      });
    }
    // Detener streams locales/remotos y peerConnection (igual que antes)
    if (this.localStream) {
      this.localStream.getTracks().forEach(track => track.stop());
      this.localStream = undefined;
    }
    if (this.remoteStream) {
      this.remoteStream.getTracks().forEach(track => track.stop());
      this.remoteStream = undefined;
    }
    if (this.peerConnection) {
      this.peerConnection.close();
      this.peerConnection = undefined;
    }
    // Cambia el estado del mensaje de videollamada a 'finalizada' y marca quién colgó
    this.mensajes = this.mensajes.map(m =>
      m.tipo === 'videollamada' && m.estado === 'pendiente'
        ? { ...m, estado: 'finalizada', finalizadaPor: 'yo' }
        : m
    );
    this.videoLlamadaActiva = false;
    this.videocallPopup = false;
  }

  toggleCamera() {
    if (this.localStream) {
      this.camaraActiva = !this.camaraActiva;
      this.localStream.getVideoTracks().forEach(track => track.enabled = this.camaraActiva);
    }
  }

  toggleMic() {
    if (this.localStream) {
      this.microfonoActivo = !this.microfonoActivo;
      this.localStream.getAudioTracks().forEach(track => track.enabled = this.microfonoActivo);
    }
  }
}
