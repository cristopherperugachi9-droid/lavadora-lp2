import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { Notificaciones } from '../compartido/notificaciones';
import { AuthService } from '../core/auth.service';
import { mensajeError } from '../core/errores';
import { TurnoFormComponent } from './turno-form.component';
import { Bahia, Turno } from './turno.modelo';
import { TurnoService } from './turno.service';

/** Panel de turnos: resumen, listado, registro, edición y eliminación (solo administrador). */
@Component({
  selector: 'app-turnos',
  imports: [DatePipe, CurrencyPipe, TurnoFormComponent],
  host: { '(document:keydown.escape)': 'cancelarEliminar()' },
  template: `
    <header class="cabecera-pagina">
      <div>
        <h1>Turnos de lavado</h1>
        <p>Cada bahía atiende un solo vehículo en proceso a la vez.</p>
      </div>
      <button class="btn" type="button" (click)="abrirNuevo()">+ Registrar turno</button>
    </header>

    <section class="cifras" aria-label="Resumen de turnos">
      <div class="cifra"><strong>{{ turnos().length }}</strong><span>Total de turnos</span></div>
      <div class="cifra en-proceso"><strong>{{ enProceso() }}</strong><span>En proceso</span></div>
      <div class="cifra terminado"><strong>{{ turnos().length - enProceso() }}</strong><span>Terminados</span></div>
      <div class="cifra"><strong>{{ bahias().length }}</strong><span>Bahías registradas</span></div>
    </section>

    <section class="tarjeta">
      <div class="barra-filtros">
        <input type="search" placeholder="Buscar por código, placa o cliente" aria-label="Buscar turno"
               [value]="busqueda()" (input)="busqueda.set($any($event.target).value)">
        <select aria-label="Filtrar por estado" [value]="filtroEstado()" (change)="filtroEstado.set($any($event.target).value)">
          <option value="">Todos los estados</option>
          <option value="EN_PROCESO">En proceso</option>
          <option value="TERMINADO">Terminados</option>
        </select>
      </div>

      <div class="tabla-contenedor">
        <table>
          <thead>
            <tr>
              <th>Código</th><th>Placa</th><th>Cliente</th><th>Ingreso</th><th class="num">Minutos</th>
              <th>Estado</th><th>Bahía</th><th class="num">Tarifa</th><th class="num">Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (t of visibles(); track t.id) {
              <tr>
                <td class="mono">{{ t.codigo }}</td>
                <td><span class="placa">{{ t.placa }}</span></td>
                <td>{{ t.clienteNombre }}</td>
                <td class="fecha">{{ t.fechaIngreso | date:'dd/MM/yyyy HH:mm' }}</td>
                <td class="num">{{ t.minutos }}</td>
                <td>
                  @if (t.estado === 'EN_PROCESO') { <span class="etiqueta etq-azul">● En proceso</span> }
                  @else { <span class="etiqueta etq-verde">✓ Terminado</span> }
                </td>
                <td>{{ t.bahiaNombre }}</td>
                <td class="num">{{ t.bahiaTarifa | currency:'USD':'symbol':'1.2-2' }}</td>
                <td>
                  <div class="acciones">
                    <button class="btn btn-linea btn-chico" type="button" (click)="abrirEdicion(t)" [attr.aria-label]="'Editar ' + t.codigo">Editar</button>
                    @if (esAdmin()) {
                      <button class="btn btn-peligro btn-chico" type="button" (click)="porEliminar.set(t)" [attr.aria-label]="'Eliminar ' + t.codigo">Eliminar</button>
                    }
                  </div>
                </td>
              </tr>
            } @empty {
              <tr><td colspan="9" class="vacio">{{ mensajeVacio() }}</td></tr>
            }
          </tbody>
        </table>
      </div>
    </section>

    @if (formAbierto()) {
      <app-turno-form [turno]="enEdicion()" [bahias]="bahias()" [ocupadas]="ocupadas()"
                      (guardado)="alGuardar($event)" (cerrado)="formAbierto.set(false)" />
    }

    @if (porEliminar(); as t) {
      <div class="velo">
        <div class="dialogo confirmar" role="alertdialog" aria-modal="true" aria-labelledby="titulo-eliminar">
          <div class="dialogo-cabecera"><h2 id="titulo-eliminar">¿Eliminar el turno {{ t.codigo }}?</h2></div>
          <div class="dialogo-cuerpo">
            <p>Vehículo <strong>{{ t.placa }}</strong> de {{ t.clienteNombre }}, en {{ t.bahiaNombre }}. No se puede deshacer.</p>
          </div>
          <div class="dialogo-pie">
            <button class="btn btn-linea" type="button" (click)="cancelarEliminar()">Cancelar</button>
            <button class="btn btn-peligro" type="button" [disabled]="eliminando()" (click)="eliminar(t)">{{ eliminando() ? 'Eliminando…' : 'Sí, eliminar' }}</button>
          </div>
        </div>
      </div>
    }
  `,
  styles: `
    .en-proceso { --c: var(--azul); }
    .terminado { --c: var(--verde); }
    .fecha { white-space: nowrap; font-variant-numeric: tabular-nums; }
    td.mono { white-space: nowrap; }
    .placa { display: inline-block; font: 600 .82rem var(--mono); letter-spacing: .04em; white-space: nowrap; padding: .15rem .5rem; border: 1.5px solid var(--borde-2); border-radius: 5px; background: var(--fondo-2); }
    .confirmar { width: min(460px, 100%); }
    .confirmar p { margin: 0; }
  `,
})
export class TurnosComponent implements OnInit {
  private readonly turnoService = inject(TurnoService);
  private readonly avisos = inject(Notificaciones);
  private readonly auth = inject(AuthService);

  readonly turnos = signal<Turno[]>([]);
  readonly bahias = signal<Bahia[]>([]);
  readonly cargando = signal(true);
  readonly busqueda = signal('');
  readonly filtroEstado = signal('');

  readonly formAbierto = signal(false);
  readonly enEdicion = signal<Turno | null>(null);
  readonly porEliminar = signal<Turno | null>(null);
  readonly eliminando = signal(false);

  /** Solo decide si se ve el botón; quien impide eliminar a otro rol es el backend (403). */
  readonly esAdmin = computed(() => this.auth.usuario()?.rol === 'ADMIN');

  // Los indicadores se calculan con los turnos reales que devolvió el API.
  readonly enProceso = computed(() => this.turnos().filter(t => t.estado === 'EN_PROCESO').length);
  /** Bahías ocupadas por otros turnos: el que se está editando no cuenta. */
  readonly ocupadas = computed(() => new Set(this.turnos()
    .filter(t => t.estado === 'EN_PROCESO' && t.id !== this.enEdicion()?.id).map(t => t.bahiaId)));
  readonly visibles = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    const estado = this.filtroEstado();
    return this.turnos().filter(t => (!estado || t.estado === estado)
      && `${t.codigo} ${t.placa} ${t.clienteNombre}`.toLowerCase().includes(texto));
  });
  readonly mensajeVacio = computed(() => {
    if (this.cargando()) return 'Cargando turnos…';
    return this.turnos().length ? 'Ningún turno coincide con la búsqueda.' : 'No hay turnos para mostrar.';
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    forkJoin({ turnos: this.turnoService.listar(), bahias: this.turnoService.listarBahias() }).subscribe({
      next: r => {
        this.turnos.set(r.turnos);
        this.bahias.set(r.bahias);
        this.cargando.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.cargando.set(false);
        this.avisos.error(mensajeError(e));
      },
    });
  }

  abrirNuevo(): void {
    this.enEdicion.set(null);
    this.formAbierto.set(true);
  }

  abrirEdicion(t: Turno): void {
    this.enEdicion.set(t);
    this.formAbierto.set(true);
  }

  alGuardar(t: Turno): void {
    this.formAbierto.set(false);
    this.avisos.ok(`Turno ${t.codigo} ${this.enEdicion() ? 'actualizado' : 'registrado'} en ${t.bahiaNombre}.`);
    this.cargar();
  }

  cancelarEliminar(): void {
    if (!this.eliminando()) this.porEliminar.set(null);
  }

  eliminar(t: Turno): void {
    this.eliminando.set(true);
    this.turnoService.eliminar(t.id).subscribe({
      next: () => {
        this.terminarEliminar();
        this.avisos.ok(`Turno ${t.codigo} eliminado.`);
      },
      error: (e: HttpErrorResponse) => {
        this.terminarEliminar();
        this.avisos.error(mensajeError(e));
      },
    });
  }

  private terminarEliminar(): void {
    this.eliminando.set(false);
    this.porEliminar.set(null);
    this.cargar();
  }
}
