export interface Comentario {
  id: number; 
  contenido: string; 
  fecha: string; 
  username: string; 
  fotoPerfil: string; 
  likes: number; 
  liked: boolean; 
  mostrarCompleto?: boolean; 
  respuestas: Comentario[]; 
  totalRespuestas: number; 
  mostrarRespuestas?: boolean;
  nuevoComentario?: string;
  mostrarInputRespuesta?: boolean;
  mostrarOpciones?: boolean;
}