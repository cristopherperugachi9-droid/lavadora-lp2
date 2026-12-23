import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

/** Marco del módulo: barra superior propia y tema visual de la lavadora (tema.css). */
@Component({
  selector: 'app-lavadora-marco',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  host: { class: 'tema-lavadora' },
  template: `
    <header>
      <div class="interior">
        <a class="marca" routerLink="/turnos">
          <svg viewBox="0 0 32 32" aria-hidden="true"><path d="M8 3v3M16 2v4M24 3v3M5 17l2.6-6.2A3 3 0 0 1 10.4 9h11.2a3 3 0 0 1 2.8 1.8L27 17M5 17h22a2 2 0 0 1 2 2v6H3v-6a2 2 0 0 1 2-2zM6 25v3M26 25v3M8 21h3M21 21h3" /></svg>
          <span>Lavadora de Autos<small>Panel de administración</small></span>
        </a>
        <nav aria-label="Principal">
          <a routerLink="/turnos" routerLinkActive="activo">Turnos</a>
          <a routerLink="/peliculas">Módulos del cine</a>
        </nav>
        <div class="usuario">
          <span class="datos"><strong>{{ auth.usuario()?.nombre }}</strong><small>{{ esAdmin() ? 'Administrador' : 'Operador' }}</small></span>
          <button type="button" (click)="auth.cerrarSesion()">Cerrar sesión</button>
        </div>
      </div>
    </header>
    <main><router-outlet /></main>
  `,
  styles: `
    :host { display: block; min-height: 100vh; }
    header { position: sticky; top: 0; z-index: 20; background: #0c2f45; color: #fff; }
    .interior { max-width: 1280px; margin: 0 auto; padding: .7rem 1.5rem; display: flex; align-items: center; gap: 1rem 2rem; flex-wrap: wrap; }
    .marca { display: flex; align-items: center; gap: .7rem; color: #fff; text-decoration: none; font-weight: 700; line-height: 1.2; }
    .marca svg { width: 34px; height: 34px; fill: none; stroke: #5fd0ee; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
    small { display: block; font-weight: 400; font-size: .75rem; color: #a9c6d6; }
    nav { display: flex; gap: .3rem; }
    nav a { color: #cfe2ec; text-decoration: none; font-weight: 600; font-size: .9rem; padding: .45rem .8rem; border-radius: 8px; }
    nav a:hover { background: rgba(255, 255, 255, .08); }
    nav a.activo { background: rgba(95, 208, 238, .2); color: #fff; }
    .usuario { margin-left: auto; display: flex; align-items: center; gap: 1rem; font-size: .88rem; line-height: 1.25; }
    .datos { text-align: right; }
    button { font: 600 .84rem var(--sans); color: #fff; background: transparent; border: 1px solid #4d7287; border-radius: 8px; padding: .45rem .8rem; cursor: pointer; }
    button:hover { background: rgba(255, 255, 255, .08); }
    main { max-width: 1280px; margin: 0 auto; padding: 2rem 1.5rem 3rem; }
    @media (max-width: 640px) {
      .interior, main { padding-left: 1rem; padding-right: 1rem; }
      .datos { display: none; }
    }
  `,
})
export class LavadoraMarcoComponent {
  readonly auth = inject(AuthService);
  readonly esAdmin = computed(() => this.auth.usuario()?.rol === 'ADMIN');
}
