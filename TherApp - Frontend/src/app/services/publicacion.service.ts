import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Publicacion } from '../interfaces/publicacion';
import { environment } from '../environments/environments';
import { Comentario } from '../interfaces/comentario';

@Injectable({
  providedIn: 'root'
})
export class PublicacionService {
  private apiUrl = `${environment.apiUrl}/publicaciones`;

  constructor(private http: HttpClient) {}

  crearPublicacion(formData: FormData): Observable<Publicacion> {
    return this.http.post<Publicacion>(this.apiUrl, formData);
  }

  obtenerPublicaciones(): Observable<Publicacion[]> {
    return this.http.get<Publicacion[]>(this.apiUrl);
  }

  obtenerPublicacionesPorUsuario(usuarioId: number): Observable<Publicacion[]> {
    return this.http.get<Publicacion[]>(`${this.apiUrl}/usuario/${usuarioId}/publicaciones`);
  }

  darLike(publicacionId: number, usuarioId: number): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/${publicacionId}/likes?usuarioId=${usuarioId}`, null);
  }

  quitarLike(publicacionId: number, usuarioId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${publicacionId}/likes?usuarioId=${usuarioId}`);
  }

  obtenerComentarios(publicacionId: number, filtro: string, usuarioId: number): Observable<Comentario[]> {
    return this.http.get<Comentario[]>(`${this.apiUrl}/${publicacionId}/comentarios`, {
      params: { filtro, usuarioId: usuarioId.toString() }
    });
  }

  agregarComentario(publicacionId: number, usuarioId: number, contenido: string): Observable<Comentario> {
    return this.http.post<Comentario>(`${this.apiUrl}/${publicacionId}/comentarios`, contenido, {
      headers: { 'Content-Type': 'text/plain' },
      params: { usuarioId: usuarioId.toString() }
    });
  }

  darLikeComentario(comentarioId: number, usuarioId: number): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/comentarios/${comentarioId}/likes`, null, {
      params: { usuarioId: usuarioId.toString() }
    });
  }

  quitarLikeComentario(comentarioId: number, usuarioId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/comentarios/${comentarioId}/likes`, {
      params: { usuarioId: usuarioId.toString() }
    });
  }

  agregarRespuesta(comentarioId: number, usuarioId: number, contenido: string): Observable<Comentario> {
    return this.http.post<Comentario>(`${this.apiUrl}/comentarios/${comentarioId}/respuestas`, contenido, {
      headers: { 'Content-Type': 'text/plain' },
      params: { usuarioId: usuarioId.toString() }
    });
  }

  obtenerRespuestas(comentarioId: number, offset: number, limit: number): Observable<Comentario[]> {
    return this.http.get<Comentario[]>(`${this.apiUrl}/comentarios/${comentarioId}/respuestas`, {
      params: { offset: offset.toString(), limit: limit.toString() }
    });
  }

  eliminarComentario(comentarioId: number, usuarioId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/comentarios/${comentarioId}`, {
      params: { usuarioId: usuarioId.toString() }
    });
  }

  getPublicacionById(id: number): Observable<Publicacion> {
    return this.http.get<Publicacion>(`${this.apiUrl}/${id}`);
  }

  obtenerFeed(usuarioId: number) {
    return this.http.get<Publicacion[]>(`${this.apiUrl}/feed/${usuarioId}`);
  }
}
