import { Component, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';

import { ChatService } from '../../services/chat.service';
import { UsuarioService } from '../../services/usuario.service';
import { Usuario } from '../../interfaces/usuario';
import { Subject, Subscription } from 'rxjs';
import { debounceTime, distinctUntilChanged, switchMap } from 'rxjs/operators';
import { EstadoService } from '../../services/estado.service';
import { environment } from '../../environments/environments';

@Component({
  selector: 'app-conversaciones',
  templateUrl: './conversaciones.component.html',
  styleUrls: ['./conversaciones.component.scss']
})
export class ConversacionesComponent implements OnInit, OnDestroy {
  userId: number = 0;
  conversaciones: Usuario[] = [];
  conversacionesFiltradas: Usuario[] = [];
  usuariosSeguidosSinConversacion: Usuario[] = [];
  usuariosSeguidosSinConversacionFiltrados: Usuario[] = [];
  masEnTherApp: Usuario[] = [];
  masEnTherAppFiltrados: Usuario[] = [];
  selectedConversacion?: Usuario | null = null;//garantizar que no sea undefined
  searchQuery: string = '';
  private searchTerms = new Subject<string>();
  mensajesSinLeer: { usuarioId: number, cantidad: number }[] = [];
  apiUrl = environment.apiUrl;
  private wsSubscription?: Subscription;
  iaId: number | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private chatService: ChatService,
    private usuarioService: UsuarioService,
    private estado: EstadoService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.userId = Number(localStorage.getItem('usuarioId'));

    this.usuarioService.getIdIA().subscribe({
      next: (id: number) => {
        this.iaId = id;

        if (!this.conversaciones.some(c => c.id === this.iaId)) {
          this.conversaciones.unshift({
            id: this.iaId,
            username: 'TherAppIA',
            nombre: 'Asistente de Apoyo Emocional',
            email: '',
            fotoPerfil: 'ia-avatar.png',
            telefono: '',
            fechaNacimiento: new Date(),
          });
        }

        if (this.userId > 0) {
          this.cargarConversaciones();
          this.cargarUsuariosSeguidosSinConversacion();
          this.cargarMasEnTherApp();

          this.wsSubscription = this.chatService.joinUserChannel(this.userId).subscribe((mensaje) => {
            if (!this.selectedConversacion || mensaje.emisorId !== this.selectedConversacion.id) {
              const idx = this.mensajesSinLeer.findIndex(m => m.usuarioId === mensaje.emisorId);
              if (idx !== -1) {
                this.mensajesSinLeer = [
                  ...this.mensajesSinLeer.slice(0, idx),
                  { usuarioId: mensaje.emisorId, cantidad: this.mensajesSinLeer[idx].cantidad + 1 },
                  ...this.mensajesSinLeer.slice(idx + 1)
                ];
              } else {
                this.mensajesSinLeer = [...this.mensajesSinLeer, { usuarioId: mensaje.emisorId, cantidad: 1 }];
              }
              this.cdr.detectChanges();
            }
          });

          this.chatService.client.subscribe(`/topic/chat-contador/${this.userId}`, (msg: any) => {
            const data = JSON.parse(msg.body);
            const idx = this.mensajesSinLeer.findIndex(m => m.usuarioId === data.usuarioId);
            if (idx !== -1) {
              this.mensajesSinLeer[idx].cantidad = data.cantidad;
            } else {
              this.mensajesSinLeer.push({ usuarioId: data.usuarioId, cantidad: data.cantidad });
            }
            this.cdr.detectChanges();
          });
        }
      },
      error: () => {
        this.iaId = null;
      }
    });

    this.searchTerms.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      switchMap((term: string) => term.length > 0 ? this.usuarioService.buscarUsuarios(term) : [])
    ).subscribe({
      next: (usuarios: Usuario[]) => {
        this.filtrarResultados(usuarios);
      },
      error: (error) => {
        console.error('Error al buscar usuarios:', error);
      }
    });
  }

  cargarConversaciones(): void {
    this.chatService.obtenerConversaciones(this.userId).subscribe({
      next: (conversaciones) => {
        const conversacionesSinIA = conversaciones.filter(c => c.id !== this.iaId);

        // IA AL PRINCIPIO
        const iaConversacion = {
          id: this.iaId!,
          username: 'TherAppIA',
          nombre: 'Asistente de Apoyo Emocional',
          email: '',
          fotoPerfil: 'ia-avatar.png',
          telefono: '',
          fechaNacimiento: new Date(),
        };

        this.conversaciones = [iaConversacion, ...conversacionesSinIA];
        this.conversacionesFiltradas = this.conversaciones;

        this.conversacionesFiltradas.forEach(conversacion => {
          this.chatService.obtenerMensajesSinLeer(this.userId, conversacion.id).subscribe(cantidad => {
            this.mensajesSinLeer.push({usuarioId: conversacion.id, cantidad: cantidad});
          });
        });
      },
      error: (error) => {
        console.error('🚨 Error al cargar las conversaciones:', error);
      }
    });
  }

  cargarUsuariosSeguidosSinConversacion(): void {
    this.usuarioService.obtenerUsuariosSeguidosSinConversacion(this.userId).subscribe({
      next: (usuarios) => {
        this.usuariosSeguidosSinConversacion = usuarios;
        this.usuariosSeguidosSinConversacionFiltrados = usuarios;
      },
      error: (error) => {
        console.error('Error al cargar los usuarios seguidos sin conversación:', error);
      }
    });
  }

  cargarMasEnTherApp(): void {
    this.usuarioService.obtenerMasEnTherApp(this.userId).subscribe({
      next: (usuarios) => {
        this.masEnTherApp = usuarios;
        this.masEnTherAppFiltrados = usuarios;
      },
      error: (error) => {
        console.error('Error al cargar los usuarios de "Más en TherApp":', error);
      }
    });
  }

  seleccionarConversacion(conversacion: Usuario): void {
    this.selectedConversacion = conversacion;
  }

  onSearch(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.searchQuery = input.value;
    if (this.searchQuery.length > 0) {
      this.searchTerms.next(this.searchQuery);
    } else {
      this.conversacionesFiltradas = this.conversaciones;
      this.usuariosSeguidosSinConversacionFiltrados = this.usuariosSeguidosSinConversacion;
      this.masEnTherAppFiltrados = this.masEnTherApp;
    }
  }

  filtrarResultados(usuarios: Usuario[]): void {
    this.conversacionesFiltradas = this.conversaciones.filter(conversacion =>
      conversacion.username.toLowerCase().includes(this.searchQuery.toLowerCase()) ||
      conversacion.nombre.toLowerCase().includes(this.searchQuery.toLowerCase())
    );

    this.usuariosSeguidosSinConversacionFiltrados = this.usuariosSeguidosSinConversacion.filter(usuario =>
      usuario.username.toLowerCase().includes(this.searchQuery.toLowerCase()) ||
      usuario.nombre.toLowerCase().includes(this.searchQuery.toLowerCase())
    );

    this.masEnTherAppFiltrados = usuarios.filter(usuario =>
      !this.usuariosSeguidosSinConversacion.some(u => u.id === usuario.id) &&
      !this.conversaciones.some(c => c.id === usuario.id)
    );
  }

  getCantidadMensajes(usuarioId: number): number {
    const entry = this.mensajesSinLeer.find(m => m.usuarioId === usuarioId);
    return entry ? entry.cantidad : 0;
  }

  abrirConversacion(usuario: Usuario | null): void {
    if (usuario && usuario.id) {
      this.selectedConversacion = usuario;

      const idx = this.mensajesSinLeer.findIndex(m => m.usuarioId === usuario.id);
      if (idx !== -1) {
        this.mensajesSinLeer = [
          ...this.mensajesSinLeer.slice(0, idx),
          { usuarioId: usuario.id, cantidad: 0 },
          ...this.mensajesSinLeer.slice(idx + 1)
        ];
        this.cdr.detectChanges();
      }

      this.estado.setEstado(true);
      this.router.navigate(['/chat', usuario.id]);
    } else {
      this.selectedConversacion = {
        id: 0,
        username: 'Desconocido',
        nombre: 'Desconocido',
        email: '',
        fotoPerfil: '',
        telefono: '',
        fechaNacimiento: new Date(),
      };
    }
  }

  ngOnDestroy(): void {
    this.wsSubscription?.unsubscribe();
  }
}