import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { PublicacionService } from '../../services/publicacion.service';
import { Publicacion } from '../../interfaces/publicacion';

@Component({
  selector: 'app-publicacion-detalle',
  templateUrl: './publicacion-detalle.component.html',
  styleUrls: ['./publicacion-detalle.component.scss']
})
export class PublicacionDetalleComponent implements OnInit {
  publicacion?: Publicacion;

  constructor(
    private route: ActivatedRoute,
    private publicacionService: PublicacionService
  ) {}

  ngOnInit(): void {
    // Suscribirse a los cambios en los parámetros de la ruta
    this.route.paramMap.subscribe(params => {
      const publicacionId = Number(params.get('id'));
      if (publicacionId) {
        this.cargarPublicacion(publicacionId);
      }
    });
  }

  cargarPublicacion(id: number): void {
    this.publicacionService.getPublicacionById(id).subscribe({
      next: (publicacion) => {
        this.publicacion = publicacion;
      },
      error: (err) => {
        console.error('Error al cargar la publicación:', err);
      }
    });
  }
}
