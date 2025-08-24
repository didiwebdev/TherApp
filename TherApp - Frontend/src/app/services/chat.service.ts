import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, Subject } from 'rxjs';
import { Client, Message } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { AuthService } from './auth.service';
import { Usuario } from '../interfaces/usuario';
import { environment } from '../environments/environments';

@Injectable({
  providedIn: 'root'
})
export class ChatService {
  public apiUrl = `${environment.apiUrl}/messages`;
  public client: Client;
  private mensajesSubject = new BehaviorSubject<any[]>([]);
  mensajes$ = this.mensajesSubject.asObservable();
  videocallSubject = new Subject<any>();

  constructor(private http: HttpClient, private auth: AuthService) {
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
        this.client.subscribe(`/topic/chat/${usuarioId}`, (message: Message) => {
          const mensaje = JSON.parse(message.body);
          const mensajesActuales = this.mensajesSubject.value;
          this.mensajesSubject.next([...mensajesActuales, mensaje]);
        });
      }
    };

    this.client.activate();
  }

  joinRoom(roomId: string): Observable<any> {
    return new Observable(observer => {
      this.client.onConnect = () => {
        this.client.subscribe(`/topic/chat/${roomId}`, (message: Message) => {
          const mensajeContenido = JSON.parse(message.body);
          observer.next(mensajeContenido); 
        });
      };
    });
  }

  joinUserChannel(userId: number): Observable<any> {
    return new Observable(observer => {
      const subscribe = () => {
        this.client.subscribe(`/topic/chat/${userId}`, (message: Message) => {
          observer.next(JSON.parse(message.body));
        });
      };

      if (this.client.connected) {
        subscribe();
      } else {
        const prevOnConnect = this.client.onConnect;
        this.client.onConnect = (frame) => {
          if (prevOnConnect) prevOnConnect(frame);
          subscribe();
        };
      }
    });
  }

  sendMessage(roomId: string, chatMessage: any): void {
    this.client.publish({ destination: `/app/chat/${roomId}`, body: JSON.stringify(chatMessage) });
  }

  obtenerMensajes(usuarioId: number, receptorId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/chat/${usuarioId}/${receptorId}`);
  }

  // ✅ Corregir la URL para enviar mensajes
  enviarMensaje(usuarioId: number, receptorId: number, contenido: string, archivo?: File): Observable<any> {
    const formData = new FormData();
    if (contenido) formData.append('contenido', contenido);
    if (archivo) formData.append('archivo', archivo);

    return this.http.post<any>(`${this.apiUrl}/chat/${usuarioId}/${receptorId}`, formData);
  }
  
  obtenerMensajesSinLeer(usuarioId: number, receptorId: number): Observable<number> {
    return this.http.get<number>(`${this.apiUrl}/sinLeer/${usuarioId}/${receptorId}`);
  }
  

  obtenerConversaciones(usuarioId: number): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(`${this.apiUrl}/conversaciones/${usuarioId}`);
  }

  sendVideoCallSignal(signal: any) {
    this.client.publish({
      destination: '/app/videocall.signal',
      body: JSON.stringify(signal)
    });
  }

  listenVideoCall(userId: number) {
    // Si ya está conectado, suscríbete inmediatamente
    if (this.client.connected) {
      this.client.subscribe(`/topic/videocall/${userId}`, (message: Message) => {
        const signal = JSON.parse(message.body);
        this.videocallSubject.next(signal);
      });
    } else {
      // Si no está conectado, espera a que se conecte
      this.client.onConnect = () => {
        this.client.subscribe(`/topic/videocall/${userId}`, (message: Message) => {
          const signal = JSON.parse(message.body);
          this.videocallSubject.next(signal);
        });
      };
    }
    return this.videocallSubject.asObservable();
  }
}