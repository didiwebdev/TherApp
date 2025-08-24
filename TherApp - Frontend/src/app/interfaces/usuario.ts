export interface Usuario {
  id: number;
  username: string;
  nombre: string;
  apellidos?: string;
  email: string;
  telefono: string;
  fechaNacimiento: Date;
  presentacion?: string;
  biografia?: string;
  ubicacion?: string;
  fotoPerfil?: string;
}