import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable } from 'rxjs';
import { Client, Message } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { Notificacion } from '../interfaces/notificacion';

@Injectable({
  providedIn: 'root'
})
export class NotificacionService {
  private client: Client;
  private notificacionesSubject = new BehaviorSubject<Notificacion[]>([]);
  notificaciones$ = this.notificacionesSubject.asObservable();
  private apiUrl = 'http://localhost:9000/api/notificaciones';

  constructor(private http: HttpClient) {
    this.client = new Client({
      webSocketFactory: () => new SockJS('http://localhost:9000/ws'),
      debug: (str) => console.log(str),
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
    });

    this.client.onConnect = () => {
      const usuarioId = localStorage.getItem('usuarioId');
      if (usuarioId) {
        this.client.subscribe(`/topic/notificaciones/${usuarioId}`, (message: Message) => {
          const payload = message.body;

          if (payload.startsWith('delete:')) {
            // ELIMINACION
            const notificacionId = parseInt(payload.split(':')[1], 10);
            const notificacionesActuales = this.notificacionesSubject.value;
            const notificacionesActualizadas = notificacionesActuales.filter(n => n.id !== notificacionId);
            this.notificacionesSubject.next(notificacionesActualizadas);
          } else {
            try {
              // NUEVA NOTI
              const nuevaNotificacion: Notificacion = JSON.parse(payload);
              const notificacionesActuales = this.notificacionesSubject.value;
              const notificacionesActualizadas = [
                nuevaNotificacion,
                ...notificacionesActuales.filter(n => n.id !== nuevaNotificacion.id)
              ];
              this.notificacionesSubject.next(notificacionesActualizadas);
            } catch (error) {
              console.error('Error al procesar el mensaje del WebSocket:', error, 'Mensaje:', payload);
            }
          }
        });
      }
    };

    this.client.activate();
  }

  obtenerNotificaciones(usuarioId: string): void {
    this.http.get<Notificacion[]>(`${this.apiUrl}/${usuarioId}`).subscribe({
      next: (notificaciones) => {
        this.notificacionesSubject.next(notificaciones);
      },
      error: (err) => {
        console.error('Error al obtener notificaciones:', err);
      }
    });
  }

  marcarNotificacionVista(id: number): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/${id}/marcar-vista`, {});
  }

  marcarTodasNotificacionesVistas(usuarioId: number): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/marcar-todas-vistas/${usuarioId}`, {});
  }
}
