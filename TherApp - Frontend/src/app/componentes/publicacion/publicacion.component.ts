import { Component, Input, OnInit } from '@angular/core';
import * as bootstrap from 'bootstrap';
import { environment } from '../../environments/environments'; // Importar el archivo de entorno
import { Publicacion } from '../../interfaces/publicacion';
import { Comentario } from '../../interfaces/comentario';
import { PublicacionService } from '../../services/publicacion.service';

@Component({
  selector: 'app-publicacion',
  templateUrl: './publicacion.component.html',
  styleUrls: ['./publicacion.component.scss']
})
export class PublicacionComponent implements OnInit {
  @Input() publicacion!: Publicacion;

  selectedPublicacion?: Publicacion; // Declare the property here
  apiUrl = environment.apiUrl; // Definir la propiedad apiUrl
  fotoPerfilUsuario: string = 'assets/default.png'; // Imagen predeterminada
  usuarioId: number = Number(localStorage.getItem('usuarioId'));
  comentarioAEliminar?: Comentario; // Comentario seleccionado para eliminar

  constructor(private publicacionService: PublicacionService) {}

  ngOnInit(): void {
    // Ensure multimedia is initialized
    if (!this.publicacion.contenidos) {
      this.publicacion.contenidos = [];
    }
    console.log('📸 Multimedia de la publicación:', this.publicacion.contenidos);

    // Initialize the mostrarComentarios property if it doesn't exist
    if (this.publicacion.mostrarComentarios === undefined) {
      this.publicacion.mostrarComentarios = false;
    }
    if (this.publicacion.comentariosCargados === undefined) {
      this.publicacion.comentariosCargados = false;
    }

    // Ensure comments are initialized
    if (!this.publicacion.comentarios) {
      this.publicacion.comentarios = [];
    }
    if (this.publicacion.nuevoComentario === undefined) {
      this.publicacion.nuevoComentario = '';
    }

    const fotoPerfil = localStorage.getItem('fotoPerfil');
    this.fotoPerfilUsuario = fotoPerfil ? fotoPerfil : 'assets/default.png';

    this.publicacion.comentarios = this.publicacion.comentarios.map(comentario => ({
      ...comentario,
      respuestas: comentario.respuestas || [], // Initialize as an empty array if undefined
      totalRespuestas: comentario.totalRespuestas || 0, // Initialize as 0 if undefined
      mostrarRespuestas: false, // Default to not showing responses
      nuevoComentario: '', // Default to an empty string
      mostrarInputRespuesta: false, // Inicializar como falso
      mostrarOpciones: false // Initialize as false
    }));
  }

  toggleLike(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    if (!usuarioId) {
      console.error('Usuario no autenticado');
      return;
    }

    if (this.publicacion.liked) {
      this.publicacionService.quitarLike(this.publicacion.id, usuarioId).subscribe(() => {
        this.publicacion.liked = false;
        this.publicacion.likes--;
      });
    } else {
      this.publicacionService.darLike(this.publicacion.id, usuarioId).subscribe(() => {
        this.publicacion.liked = true;
        this.publicacion.likes++;
      });
    }
  }

  openComentariosModal(publicacion: Publicacion): void {
    this.selectedPublicacion = publicacion; // Assign the selected publication
    const modal = new bootstrap.Modal(document.getElementById('comentariosModal')!);
    modal.show();
  }

  comentar(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));

    console.log('Usuario ID:', usuarioId);
    console.log('Contenido del comentario:', this.publicacion.nuevoComentario);

    if (!usuarioId || !this.publicacion.nuevoComentario?.trim()) {
      console.error('Usuario no autenticado o comentario vacío');
      return;
    }

    this.publicacionService.agregarComentario(this.publicacion.id, usuarioId, this.publicacion.nuevoComentario).subscribe({
      next: (comentario) => {
        console.log('Comentario agregado:', comentario);
        this.publicacion.comentarios.unshift({
          ...comentario,
          mostrarCompleto: false // Inicializa la propiedad
        });
        this.publicacion.nuevoComentario = ''; // Limpiar el campo de texto
      },
      error: (err) => {
        console.error('Error al agregar comentario:', err);
      }
    });
  }

  toggleLikeComentario(comentario: Comentario): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    if (!usuarioId) {
      console.error('Usuario no autenticado');
      return;
    }
  
    if (comentario.liked) {
      this.publicacionService.quitarLikeComentario(comentario.id, usuarioId).subscribe(() => {
        comentario.liked = false;
        comentario.likes--;
      });
    } else {
      this.publicacionService.darLikeComentario(comentario.id, usuarioId).subscribe(() => {
        comentario.liked = true;
        comentario.likes++;
      });
    }
  }

  toggleOpciones(index: number) {
    const opciones = document.getElementById(`opciones-${index}`);
  
    if (opciones) {
      opciones.style.display = opciones.style.display === 'block' ? 'none' : 'block';
    }
  }
  
  get nuevoComentario(): string {
    return this.selectedPublicacion?.nuevoComentario || '';
  }

  set nuevoComentario(value: string) {
    if (this.selectedPublicacion) {
      this.selectedPublicacion.nuevoComentario = value;
    }
  }

  get tieneVariosContenidos(): boolean {
    return this.publicacion.contenidos && this.publicacion.contenidos.length > 1;
  }

  getTiempoTranscurrido(fecha: string): string {
    const ahora = new Date();
    const fechaObjeto = new Date(fecha);
    const diferencia = Math.floor((ahora.getTime() - fechaObjeto.getTime()) / 1000); // Diferencia en segundos

    if (diferencia < 60) {
      return `${diferencia} segundos`;
    } else if (diferencia < 3600) {
      const minutos = Math.floor(diferencia / 60);
      return `${minutos} ${minutos === 1 ? 'minuto' : 'minutos'}`;
    } else if (diferencia < 86400) {
      const horas = Math.floor(diferencia / 3600);
      return `${horas} ${horas === 1 ? 'hora' : 'horas'}`;
    } else if (diferencia < 604800) {
      const dias = Math.floor(diferencia / 86400);
      return `${dias} ${dias === 1 ? 'día' : 'días'}`;
    } else {
      const semanas = Math.floor(diferencia / 604800);
      return `${semanas} ${semanas === 1 ? 'semana' : 'semanas'}`;
    }
  }

  toggleComentarios(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    if (!usuarioId) {
      console.error('Usuario no autenticado');
      return;
    }

    this.publicacion.mostrarComentarios = !this.publicacion.mostrarComentarios;

    if (this.publicacion.mostrarComentarios && !this.publicacion.comentariosCargados) {
      this.publicacionService.obtenerComentarios(this.publicacion.id, 'fecha', usuarioId).subscribe(comentarios => {
        this.publicacion.comentarios = comentarios.map(comentario => ({
          ...comentario,
          mostrarCompleto: false,
          mostrarRespuestas: false,
          mostrarInputRespuesta: false,
          totalRespuestas: comentario.totalRespuestas || 0 // Asegúrate de inicializar totalRespuestas
        }));
        this.publicacion.comentariosCargados = true;
      });
    }
  }

  agregarComentario(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    if (!usuarioId || !this.nuevoComentario.trim()) {
      return;
    }

    this.publicacionService.agregarComentario(this.publicacion.id, usuarioId, this.nuevoComentario).subscribe(comentario => {
      this.publicacion.comentarios.unshift({
        ...comentario,
        mostrarCompleto: false // Initialize the property
      });
      this.nuevoComentario = ''; // Limpiar el campo
    });
  }

  filtrarComentarios(filtro: string): void {
    const usuarioId = Number(localStorage.getItem('usuarioId')); // Obtener el ID del usuario actual
    if (!usuarioId) {
      console.error('Usuario no autenticado');
      return;
    }
  
    this.publicacionService.obtenerComentarios(this.publicacion.id, filtro, usuarioId).subscribe(comentarios => {
      this.publicacion.comentarios = comentarios.map(comentario => ({
        ...comentario,
        mostrarCompleto: false // Inicializa la propiedad
      }));
    });
  }

  responder(comentario: Comentario): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    if (!usuarioId || !comentario.nuevoComentario?.trim()) {
      return;
    }
  
    this.publicacionService.agregarRespuesta(comentario.id, usuarioId, comentario.nuevoComentario).subscribe(respuesta => {
      if (!comentario.respuestas) {
        comentario.respuestas = [];
      }
      comentario.respuestas.unshift(respuesta);
      comentario.nuevoComentario = ''; // Limpiar el campo de texto
      comentario.totalRespuestas = (comentario.totalRespuestas || 0) + 1;
    });
  }
  
  cargarRespuestas(comentario: Comentario, offset: number, limit: number): void {
    this.publicacionService.obtenerRespuestas(comentario.id, offset, limit).subscribe(respuestas => {
      if (!comentario.respuestas) {
        comentario.respuestas = [];
      }
      comentario.respuestas.push(...respuestas);
      comentario.mostrarRespuestas = true;
    });
  }

  mostrarInputRespuesta(comentario: Comentario): void {
    comentario.mostrarInputRespuesta = !comentario.mostrarInputRespuesta; // Alternar visibilidad
  }

  toggleLikeRespuesta(respuesta: Comentario): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    if (!usuarioId) {
      console.error('Usuario no autenticado');
      return;
    }

    if (respuesta.liked) {
      this.publicacionService.quitarLikeComentario(respuesta.id, usuarioId).subscribe(() => {
        respuesta.liked = false;
        respuesta.likes--;
      });
    } else {
      this.publicacionService.darLikeComentario(respuesta.id, usuarioId).subscribe(() => {
        respuesta.liked = true;
        respuesta.likes++;
      });
    }
  }

  toggleOpcionesComentario(comentarioId: number): void {
    const comentario = this.buscarComentarioPorId(comentarioId);
    if (comentario) {
      comentario.mostrarOpciones = !comentario.mostrarOpciones;
    }
  }

  puedeEliminarComentario(comentario: Comentario): boolean {
    const usuarioActual = localStorage.getItem('usuario');
    return comentario.username === usuarioActual || this.publicacion.username === usuarioActual;
  }

  eliminarComentario(comentario: Comentario): void {
    this.publicacionService.eliminarComentario(comentario.id, this.usuarioId).subscribe(() => {
      this.publicacion.comentarios = this.publicacion.comentarios.filter(c => c.id !== comentario.id);
    });
  }

  abrirModalEliminar(comentario: Comentario): void {
    this.comentarioAEliminar = comentario; // Guardar el comentario seleccionado
    const modal = new bootstrap.Modal(document.getElementById('confirmarEliminarModal')!);
    modal.show();
  }

  eliminarComentarioConfirmado(): void {
    if (this.comentarioAEliminar) {
      this.publicacionService.eliminarComentario(this.comentarioAEliminar.id, this.usuarioId).subscribe(() => {
        // Eliminar el comentario de la lista local
        this.publicacion.comentarios = this.publicacion.comentarios.filter(c => c.id !== this.comentarioAEliminar?.id);
        this.comentarioAEliminar = undefined; // Limpiar el comentario seleccionado
        const modal = bootstrap.Modal.getInstance(document.getElementById('confirmarEliminarModal')!);
        modal?.hide();
      });
    }
  }

  buscarComentarioPorId(comentarioId: number): Comentario | undefined {
    for (const comentario of this.publicacion.comentarios) {
      if (comentario.id === comentarioId) {
        return comentario;
      }
      const respuesta = comentario.respuestas.find(r => r.id === comentarioId);
      if (respuesta) {
        return respuesta;
      }
    }
    return undefined;
  }
}