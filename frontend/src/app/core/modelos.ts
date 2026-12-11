/** Contratos del API REST /api/v1 (los mismos nombres que los DTO de Spring). */

export interface ApiError {
  fecha: string;
  estado: number;
  error: string;
  mensaje: string;
  ruta: string;
  errores: Record<string, string>;
}

export interface Sesion {
  token: string;
  expira: string;
  username: string;
  nombre: string;
  rol: string;
}

export interface Director {
  id: number;
  nombre: string;
  nacionalidad: string;
  totalPeliculas: number;
}

export interface Pelicula {
  id: number;
  codigo: string;
  titulo: string;
  directorId: number;
  directorNombre: string;
  anioEstreno: number;
  genero: string;
  precioEntrada: number;
  boletosTotal: number;
  boletosDisponibles: number;
  origen: 'CINE' | 'DISTRIBUIDORA';
  creadoEn: string;
}

export interface PeliculaRequest {
  codigo: string;
  titulo: string;
  directorId: number;
  anioEstreno: number;
  genero: string;
  precioEntrada: number;
  boletosTotal: number;
}

export interface Cliente {
  id: number;
  cedula: string;
  nombre: string;
  apellido: string;
  correo: string;
  telefono: string | null;
  fechaRegistro: string;
  reservasActivos: number;
}

export interface Reserva {
  id: number;
  clienteId: number;
  clienteNombre: string;
  clienteCedula: string;
  fechaReserva: string;
  fechaFuncion: string;
  fechaCancelacion: string | null;
  estado: 'ACTIVA' | 'CANCELADA';
  recargo: number;
  vencida: boolean;
  detalles: { peliculaId: number; codigo: string; titulo: string; cantidad: number }[];
}

export interface ReservaRequest {
  clienteId: number;
  fechaFuncion: string;
  detalles: { peliculaId: number; cantidad: number }[];
}

export interface Usuario {
  id: number;
  cedula: string;
  username: string;
  nombre: string;
  rol: 'ADMIN' | 'TAQUILLERO';
  activo: boolean;
  tieneClave: boolean;
  creadoEn: string;
}

export interface UsuarioRequest {
  cedula: string;
  nombre: string;
  username: string;
  password: string;
  rol: string;
}

export interface ResultadoFila {
  fila: number;
  correcto: boolean;
  id: number | null;
  mensaje: string | null;
  errores: Record<string, string>;
}

export interface ResultadoCarga {
  recibidas: number;
  correctas: number;
  errores: number;
  tiempoServidorMs: number;
  resultados: ResultadoFila[];
}

export interface Pagina<T> {
  contenido: T[];
  total: number;
}

/** El misma cartelera que el CHECK ck_pelicula_genero de bd.sql. */
export const GENEROS: { valor: string; nombre: string }[] = [
  { valor: 'ACCION', nombre: 'Acción' },
  { valor: 'COMEDIA', nombre: 'Comedia' },
  { valor: 'DRAMA', nombre: 'Drama' },
  { valor: 'TERROR', nombre: 'Terror' },
  { valor: 'ROMANCE', nombre: 'Romance' },
  { valor: 'CIENCIA_FICCION', nombre: 'Ciencia ficción' },
  { valor: 'ANIMACION', nombre: 'Animación' },
  { valor: 'DOCUMENTAL', nombre: 'Documental' },
];

export function nombreGenero(valor: string): string {
  return GENEROS.find(g => g.valor === valor)?.nombre ?? valor;
}
