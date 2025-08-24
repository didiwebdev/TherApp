import { Comentario } from './comentario';
import { Multimedia } from './multimedia';

export interface Publicacion {
  id: number;
  username: string;
  fotoPerfil: string;
  texto: string;
  contenidos: Multimedia[];
  likes: number;
  liked: boolean;
  comentarios: Comentario[];
  fechaPublicacion: string;
  numeroComentarios: number;
  mostrarInputComentario?: boolean;
  nuevoComentario?: string;
  mostrarComentarios?: boolean;
  comentariosCargados?: boolean;
}