export interface Notificacion {
  id: number;
  mensaje: string;
  vista: boolean;
  fecha: Date;
  usuarioLikeUsername?: string;
  usuarioLikeId?: number; 
  esSeguimiento?: boolean; 
  siguiendo?: boolean; 
  publicacionId?: number;
  preview?: string;
  comentarioId?: number;
  comentarioContenido?: string;
}
