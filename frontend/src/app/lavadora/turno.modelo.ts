/** Contratos del API /api/v1/turnos y /api/v1/bahias (los mismos nombres que los DTO de Spring). */

export type EstadoTurno = 'EN_PROCESO' | 'TERMINADO';

export interface Bahia {
  id: number;
  nombre: string;
  tarifa: number;
}

export interface TurnoRequest {
  codigo: string;
  placa: string;
  clienteNombre: string;
  fechaIngreso: string;
  minutos: number;
  estado: EstadoTurno;
  bahiaId: number;
}

export interface Turno extends TurnoRequest {
  id: number;
  bahiaNombre: string;
  bahiaTarifa: number;
}
