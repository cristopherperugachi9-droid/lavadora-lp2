import { DOCUMENT } from '@angular/common';
import { Injectable, NgZone, effect, inject } from '@angular/core';
import { AuthService } from './auth.service';

/** Tiempo máximo sin interacción antes de cerrar la sesión. */
export const INACTIVIDAD_MS = 60_000;

/** Interacciones que cuentan como actividad: mouse, clics, teclado y scroll. */
const EVENTOS = ['mousemove', 'mousedown', 'click', 'keydown', 'wheel', 'scroll', 'touchstart'] as const;

/**
 * Cierra la sesión tras 1 minuto sin actividad. Solo vigila mientras hay sesión;
 * cada interacción reinicia el contador. Los listeners corren fuera de la zona
 * de Angular para no disparar detección de cambios en cada movimiento.
 */
@Injectable({ providedIn: 'root' })
export class InactividadService {
  private readonly auth = inject(AuthService);
  private readonly zona = inject(NgZone);
  private readonly doc = inject(DOCUMENT);
  private temporizador: ReturnType<typeof setTimeout> | undefined;
  private readonly reiniciar = () => this.programar();

  constructor() {
    effect(() => (this.auth.autenticado() ? this.vigilar() : this.detener()));
  }

  private vigilar(): void {
    this.zona.runOutsideAngular(() => {
      for (const e of EVENTOS) this.doc.addEventListener(e, this.reiniciar, { capture: true, passive: true });
    });
    this.programar();
  }

  private detener(): void {
    clearTimeout(this.temporizador);
    this.temporizador = undefined;
    for (const e of EVENTOS) this.doc.removeEventListener(e, this.reiniciar, { capture: true });
  }

  private programar(): void {
    clearTimeout(this.temporizador);
    this.temporizador = setTimeout(() => this.zona.run(() => this.auth.cerrarSesion('inactividad')), INACTIVIDAD_MS);
  }
}
