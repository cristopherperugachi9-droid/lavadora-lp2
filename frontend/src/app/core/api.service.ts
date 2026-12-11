import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { Director, Cliente, Pelicula, PeliculaRequest, Pagina, Reserva, ReservaRequest, ResultadoCarga, Usuario, UsuarioRequest } from './modelos';

const API = '/api/v1';

/** Todas las pantallas hablan con el backend solo por aquí: REST bajo /api/v1 con JWT. */

@Injectable({ providedIn: 'root' })
export class PeliculaService {
  private readonly http = inject(HttpClient);

  listar(q: string, genero: string, pagina: number, tamano: number): Observable<Pagina<Pelicula>> {
    let params = new HttpParams().set('pagina', pagina).set('tamano', tamano);
    if (q.trim()) params = params.set('q', q.trim());
    if (genero) params = params.set('genero', genero);
    return this.http.get<Pelicula[]>(`${API}/peliculas`, { params, observe: 'response' }).pipe(
      map(r => ({ contenido: r.body ?? [], total: Number(r.headers.get('X-Total-Count') ?? 0) }))
    );
  }

  /** Para los selects (reservas): la primera página grande de películas. */
  todos(): Observable<Pelicula[]> {
    return this.listar('', '', 0, 100).pipe(map(p => p.contenido));
  }

  crear(datos: PeliculaRequest): Observable<Pelicula> {
    return this.http.post<Pelicula>(`${API}/peliculas`, datos);
  }

  actualizar(id: number, datos: PeliculaRequest): Observable<Pelicula> {
    return this.http.put<Pelicula>(`${API}/peliculas/${id}`, datos);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/peliculas/${id}`);
  }
}

@Injectable({ providedIn: 'root' })
export class DirectorService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Director[]> {
    return this.http.get<Director[]>(`${API}/directores`);
  }

  crear(datos: { nombre: string; nacionalidad: string }): Observable<Director> {
    return this.http.post<Director>(`${API}/directores`, datos);
  }
}

@Injectable({ providedIn: 'root' })
export class ClienteService {
  private readonly http = inject(HttpClient);

  listar(q = ''): Observable<Cliente[]> {
    const params = q.trim() ? new HttpParams().set('q', q.trim()) : undefined;
    return this.http.get<Cliente[]>(`${API}/clientes`, { params });
  }

  crear(datos: Omit<Cliente, 'id' | 'fechaRegistro' | 'reservasActivos'>): Observable<Cliente> {
    return this.http.post<Cliente>(`${API}/clientes`, datos);
  }
}

/** Carga masiva desde CSV: cada llamada envía un lote (máximo 500 filas). */
@Injectable({ providedIn: 'root' })
export class CargaService {
  private readonly http = inject(HttpClient);

  enviar(tipo: 'directores' | 'peliculas' | 'clientes' | 'reservas' | 'usuarios', filas: object[]): Observable<ResultadoCarga> {
    return this.http.post<ResultadoCarga>(`${API}/carga/${tipo}`, filas);
  }
}

/** Solo para administradores: el backend responde 403 a los demás. */
@Injectable({ providedIn: 'root' })
export class UsuarioService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(`${API}/usuarios`);
  }

  registrar(datos: UsuarioRequest): Observable<Usuario> {
    return this.http.post<Usuario>(`${API}/usuarios`, datos);
  }

  cambiarActivo(id: number, activo: boolean): Observable<Usuario> {
    return this.http.patch<Usuario>(`${API}/usuarios/${id}/activo`, { activo });
  }
}

@Injectable({ providedIn: 'root' })
export class ReservaService {
  private readonly http = inject(HttpClient);

  listar(estado: string): Observable<Reserva[]> {
    const params = estado ? new HttpParams().set('estado', estado) : undefined;
    return this.http.get<Reserva[]>(`${API}/reservas`, { params });
  }

  registrar(datos: ReservaRequest): Observable<Reserva> {
    return this.http.post<Reserva>(`${API}/reservas`, datos);
  }

  cancelar(id: number): Observable<Reserva> {
    return this.http.post<Reserva>(`${API}/reservas/${id}/cancelacion`, null);
  }
}
