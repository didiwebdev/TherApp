import { Component, OnInit } from '@angular/core';
import { Card } from '../../interfaces/card';
import { Publicacion } from '../../interfaces/publicacion';
import { PublicacionService } from '../../services/publicacion.service';

@Component({
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrl: './home.component.scss'
})
export class HomeComponent implements OnInit {
  publicaciones: Publicacion[] = [];

  constructor(private publicacionService: PublicacionService) {}

  ngOnInit(): void {
    const usuarioId = Number(localStorage.getItem('usuarioId'));
    this.publicacionService.obtenerFeed(usuarioId).subscribe({
      next: (publicaciones) => {
        this.publicaciones = publicaciones;
      },
      error: (err) => {
        console.error('Error al cargar el feed:', err);
      }
    });
  }
}
