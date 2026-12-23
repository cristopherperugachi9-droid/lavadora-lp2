import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Bahia, Turno, TurnoRequest } from './turno.modelo';

const API = '/api/v1';

/** Llamadas REST del módulo. El token JWT lo agrega authInterceptor. */
@Injectable({ providedIn: 'root' })
export class TurnoService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Turno[]> {
    return this.http.get<Turno[]>(`${API}/turnos`);
  }

  crear(datos: TurnoRequest): Observable<Turno> {
    return this.http.post<Turno>(`${API}/turnos`, datos);
  }

  actualizar(id: number, datos: TurnoRequest): Observable<Turno> {
    return this.http.put<Turno>(`${API}/turnos/${id}`, datos);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/turnos/${id}`);
  }

  listarBahias(): Observable<Bahia[]> {
    return this.http.get<Bahia[]>(`${API}/bahias`);
  }
}
