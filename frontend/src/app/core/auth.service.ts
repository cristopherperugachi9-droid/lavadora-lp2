import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { Sesion } from './modelos';

const CLAVE = 'cine.sesion';

/** Guarda el JWT en sessionStorage (se borra al cerrar la pestaña). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly sesion = signal<Sesion | null>(this.leer());

  readonly usuario = computed(() => this.sesion());
  readonly autenticado = computed(() => this.sesion() !== null);

  get token(): string | null {
    return this.sesion()?.token ?? null;
  }

  iniciarSesion(username: string, password: string): Observable<Sesion> {
    return this.http.post<Sesion>('/api/v1/auth/login', { username, password }).pipe(
      tap(s => {
        sessionStorage.setItem(CLAVE, JSON.stringify(s));
        this.sesion.set(s);
      })
    );
  }

  /**
   * Cierra la sesión: revoca el token en el servidor (sin esperar respuesta),
   * borra las credenciales guardadas y vuelve al login sin dejar la página
   * protegida en el historial.
   */
  cerrarSesion(motivo?: 'expirada' | 'inactividad'): void {
    if (this.token && motivo !== 'expirada') {
      // El interceptor agrega el token: se suscribe antes de borrarlo.
      this.http.post('/api/v1/auth/logout', null).subscribe({ error: () => undefined });
    }
    sessionStorage.removeItem(CLAVE);
    this.sesion.set(null);
    this.router.navigate(['/login'], { replaceUrl: true, ...(motivo ? { queryParams: { motivo } } : {}) });
  }

  private leer(): Sesion | null {
    try {
      const s = JSON.parse(sessionStorage.getItem(CLAVE) ?? 'null') as Sesion | null;
      return s && new Date(s.expira).getTime() > Date.now() ? s : null;
    } catch {
      return null;
    }
  }
}
