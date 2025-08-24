import { Component, OnInit } from '@angular/core';
import { AuthService } from '../../services/auth.service';
import { Router } from '@angular/router';
import { UsuarioService } from '../../services/usuario.service';
import { Usuario } from '../../interfaces/usuario';
import { debounceTime, distinctUntilChanged, switchMap, BehaviorSubject } from 'rxjs';
import { Subject } from 'rxjs';
import { environment } from '../../environments/environments';
import { NotificacionService } from '../../services/notificacion.service';
import { SeguidoresService } from '../../services/seguidores.service';
import { Notificacion } from '../../interfaces/notificacion';
import * as bootstrap from 'bootstrap';

@Component({
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.scss']
})
export class HeaderComponent implements OnInit {
  logged: boolean = false;
  usuario?: string;
  searchQuery: string = '';
  resultadosBusqueda: Usuario[] = [];
  private searchTerms = new Subject<string>();
  esAdmin: boolean = false; 
  esTerapeuta: boolean = false;
  apiUrl = environment.apiUrl;
  notificaciones: any[] = [];
  notificacionCount: number = 0; 
  notificaciones$ = new BehaviorSubject<any[]>([]);

  constructor(private auth: AuthService, private router: Router, private usuarioService: UsuarioService, private notificacionService: NotificacionService, private seguidoresService: SeguidoresService) {}

  ngOnInit(): void {
    this.auth.isLoggedIn().subscribe(loggedIn => {
      this.logged = loggedIn;
      if (this.logged) {
        this.usuario = localStorage.getItem('usuario') || '';
        this.verificarAdmin();
        this.checkIfTerapeuta();
      }
    });

    this.searchTerms.pipe(
      debounceTime(300), 
      distinctUntilChanged(), 
      switchMap((term: string) => term.length > 0 ? this.usuarioService.buscarUsuarios(term) : [])
    ).subscribe({
      next: (usuarios: Usuario[]) => {
        this.resultadosBusqueda = usuarios;
      },
      error: (error) => {
        console.error('Error al buscar usuarios:', error);
      }
    });


    const usuarioId = localStorage.getItem('usuarioId');
    if (usuarioId) {
      this.notificacionService.obtenerNotificaciones(usuarioId);
      this.notificacionService.notificaciones$.subscribe((notificaciones) => {
        console.log('Notificaciones recibidas:', notificaciones); 
        this.notificaciones = notificaciones.map((notificacion) => ({
          ...notificacion,
          siguiendo: notificacion.siguiendo || false 
        }));
        this.notificacionCount = notificaciones.filter((n) => !n.vista).length;
        this.notificaciones$.next(this.notificaciones);
      });
    }

  }

  verificarAdmin(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    this.usuarioService.esAdmin(usuarioId).subscribe((esAdmin: boolean) => {
      this.esAdmin = esAdmin;
    });
  }

  checkIfTerapeuta(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    this.usuarioService.esTerapeuta(usuarioId).subscribe((esTerapeuta: boolean) => {
      this.esTerapeuta = esTerapeuta;
    });
  }

  redirectHome(): void {
    if (this.logged) {
      this.router.navigate(['/home']);
    } else {
      this.router.navigate(['/']);
    }
  }

  cerrarSesion(): void {
    this.auth.logout();
    this.router.navigate(['/']);
  }

  onSearch(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.searchQuery = input.value;
    if (this.searchQuery.length > 0) {
      this.searchTerms.next(this.searchQuery);
    } else {
      this.resultadosBusqueda = []; 
    }
  }

  buscarUsuarios(): void {
    if (this.searchQuery.trim()) {
      this.router.navigate(['/resultados-busqueda'], { queryParams: { query: this.searchQuery } });
    }
  }

  verPerfil(username: string): void {
    this.router.navigate(['/perfil', username]);
  }

  clearNotificaciones(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    if (!usuarioId) {
      console.error('Usuario no autenticado');
      return;
    }

    this.notificacionService.marcarTodasNotificacionesVistas(usuarioId).subscribe({
      next: () => {
        this.notificaciones.forEach((notificacion) => {

          notificacion.vista = true;
        });
        this.notificacionCount = 0;
      },
      error: (err) => {
        console.error('Error al marcar todas las notificaciones como vistas:', err);
      }
    });
  }

  onDropdownOpen(): void {
    console.log('Dropdown abierto');
  }

  onDropdownClose(): void {
    console.log('Dropdown cerrado');
    this.clearNotificaciones(); 
  }

  onDropdownToggle(): void {
    const dropdown = document.getElementById('notificacionesDropdown');
    if (dropdown?.getAttribute('aria-expanded') === 'true') {
      console.log('Dropdown abierto');
    } else {
      console.log('Dropdown cerrado');
      this.clearNotificaciones();
    }
  }

  get tieneNotificacionesNoVistas(): boolean {
    return this.notificaciones.some(notificacion => !notificacion.vista);
  }

  getVideoThumbnail(videoUrl: string): string {
  const videoFilename = videoUrl.split('/').pop(); 
  return `http://localhost:9000/api/videos/thumbnail/${encodeURIComponent(videoFilename || '')}`;
}

  toggleSeguir(notificacion: Notificacion, event: Event): void {
  event.stopPropagation(); 
  const usuarioId = Number(localStorage.getItem('usuarioId'));
  if (!usuarioId) {
    console.error('Usuario no autenticado');
    return;
  }

  if (notificacion.usuarioLikeId === undefined) {
    console.error('El ID del usuario a seguir o dejar de seguir es indefinido');
    return;
  }

  if (notificacion.siguiendo) {
    this.seguidoresService.dejarDeSeguirUsuario(usuarioId, notificacion.usuarioLikeId).subscribe(() => {
      notificacion.siguiendo = false;
    });
  } else {
    this.seguidoresService.seguirUsuario(usuarioId, notificacion.usuarioLikeId).subscribe(() => {
      notificacion.siguiendo = true;
    });
  }
}

marcarTodasComoVistas(event: Event): void {
  event.stopPropagation();
  const usuarioId = Number(localStorage.getItem('usuarioId'));
  if (!usuarioId) {
    console.error('Usuario no autenticado');
    return;
  }

  this.notificacionService.marcarTodasNotificacionesVistas(usuarioId).subscribe({
    next: () => {
      this.notificaciones.forEach((notificacion) => {
        notificacion.vista = true; 
      });
      this.notificacionCount = 0;
      console.log('Todas las notificaciones se han marcado como vistas.');
    },
    error: (err) => {
      console.error('Error al marcar todas las notificaciones como vistas:', err);
    }
  });
}
}
