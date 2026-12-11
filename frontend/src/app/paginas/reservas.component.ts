import { HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ErrorCampoComponent } from '../compartido/error-campo.component';
import { Notificaciones } from '../compartido/notificaciones';
import { ClienteService, PeliculaService, ReservaService } from '../core/api.service';
import { aplicarErroresServidor, mensajeError } from '../core/errores';
import { Cliente, Pelicula, Reserva } from '../core/modelos';
import { fechaEntreMananaY, hoyMas, peliculasSinRepetir } from '../core/validadores';

const PLAZO_MAXIMO = 30;
const MAX_PELICULAS = 5;

@Component({
  selector: 'app-reservas',
  imports: [ReactiveFormsModule, ErrorCampoComponent, DatePipe, CurrencyPipe],
  template: `
    <header class="cabecera-pagina">
      <div>
        <h1>Reservas</h1>
        <p>Cada reserva se guarda completo o no se guarda: si una película no alcanza, no se descuenta ninguno.</p>
      </div>
      <button class="btn" type="button" (click)="abrirNuevo()">+ Nueva reserva</button>
    </header>

    <section class="tarjeta">
      <div class="barra-filtros">
        <select [formControl]="filtroEstado" aria-label="Filtrar por estado">
          <option value="">Todos</option>
          <option value="ACTIVA">Activos</option>
          <option value="CANCELADA">Canceladas</option>
        </select>
      </div>
      <div class="tabla-contenedor">
        <table>
          <thead>
            <tr><th>#</th><th>Cliente</th><th>Películas</th><th>Reservada</th><th>Función</th><th>Estado</th><th class="num">Recargo</th><th></th></tr>
          </thead>
          <tbody>
            @for (p of reservas(); track p.id) {
              <tr>
                <td class="secundario">{{ p.id }}</td>
                <td><strong>{{ p.clienteNombre }}</strong><div class="secundario mono">{{ p.clienteCedula }}</div></td>
                <td>
                  @for (d of p.detalles; track d.peliculaId) {
                    <div>{{ d.titulo }} @if (d.cantidad > 1) { <span class="secundario">×{{ d.cantidad }}</span> }</div>
                  }
                </td>
                <td>{{ p.fechaReserva | date:'dd/MM/yyyy' }}</td>
                <td>{{ p.fechaFuncion | date:'dd/MM/yyyy' }}</td>
                <td>
                  @if (p.estado === 'CANCELADA') { <span class="etiqueta etq-gris">Cancelada {{ p.fechaCancelacion | date:'dd/MM' }}</span> }
                  @else if (p.vencida) { <span class="etiqueta etq-rojo">Vencida</span> }
                  @else { <span class="etiqueta etq-verde">Activo</span> }
                </td>
                <td class="num">{{ p.recargo > 0 ? (p.recargo | currency:'USD':'symbol':'1.2-2') : '—' }}</td>
                <td>
                  @if (p.estado === 'ACTIVA') {
                    <div class="acciones"><button class="btn btn-linea btn-chico" type="button" (click)="cancelar(p)" [disabled]="devolviendo() === p.id">Registrar cancelación</button></div>
                  }
                </td>
              </tr>
            } @empty {
              <tr><td colspan="8" class="vacio">No hay reservas con ese estado.</td></tr>
            }
          </tbody>
        </table>
      </div>
    </section>

    @if (dialogo()) {
      <div class="velo" (click)="cerrar()">
        <form class="dialogo" [formGroup]="form" (ngSubmit)="guardar()" (click)="$event.stopPropagation()" novalidate>
          <div class="dialogo-cabecera">
            <div>
              <h2>Nueva reserva</h2>
              <p class="secundario">Hasta {{ maxPeliculas }} películas distintas y {{ plazo }} días de plazo. Cancelar sin costo hasta 2 días antes; $1,00 el día anterior y $2,50 el mismo día.</p>
            </div>
            <button class="cerrar" type="button" (click)="cerrar()" aria-label="Cerrar">×</button>
          </div>

          <div class="dialogo-cuerpo">
            @if (errorGeneral()) { <div class="aviso aviso-error" role="alert">{{ errorGeneral() }}</div> }

            <div class="rejilla">
              <div class="campo">
                <label for="cliente">Cliente *</label>
                <select id="cliente" formControlName="clienteId" [class.invalido]="form.controls.clienteId.invalid && form.controls.clienteId.touched">
                  <option [ngValue]="null" disabled>Elige un cliente…</option>
                  @for (l of clientes(); track l.id) {
                    <option [ngValue]="l.id">{{ l.apellido }}, {{ l.nombre }} · {{ l.cedula }}{{ l.reservasActivos ? ' (' + l.reservasActivos + ' activos)' : '' }}</option>
                  }
                </select>
                <app-error-campo [control]="form.controls.clienteId" nombre="El cliente" />
              </div>
              <div class="campo">
                <label for="fecha">Fecha de la función *</label>
                <input id="fecha" type="date" formControlName="fechaFuncion" [min]="manana" [max]="limite"
                       [class.invalido]="form.controls.fechaFuncion.invalid && form.controls.fechaFuncion.touched">
                <app-error-campo [control]="form.controls.fechaFuncion" nombre="La fecha" />
              </div>
            </div>

            <fieldset formArrayName="detalles">
              <legend>Películas</legend>
              @for (fila of detalles.controls; track fila; let i = $index) {
                <div class="fila-detalle" [formGroupName]="i">
                  <div class="campo">
                    <select formControlName="peliculaId" [attr.aria-label]="'Película ' + (i + 1)"
                            [class.invalido]="fila.controls.peliculaId.invalid && fila.controls.peliculaId.touched">
                      <option [ngValue]="null" disabled>Elige una película…</option>
                      @for (b of peliculas(); track b.id) {
                        <option [ngValue]="b.id" [disabled]="b.boletosDisponibles === 0">{{ b.titulo }} — {{ b.boletosDisponibles }} disp.</option>
                      }
                    </select>
                    <app-error-campo [control]="fila.controls.peliculaId" nombre="La película" />
                  </div>
                  <div class="campo">
                    <input type="number" formControlName="cantidad" min="1" max="5" [attr.aria-label]="'Cantidad ' + (i + 1)"
                           [class.invalido]="fila.controls.cantidad.invalid && (fila.controls.cantidad.touched || fila.controls.cantidad.dirty)">
                    <app-error-campo [control]="fila.controls.cantidad" nombre="La cantidad" />
                  </div>
                  <button class="btn btn-peligro btn-icono" type="button" (click)="quitarFila(i)" [disabled]="detalles.length === 1" aria-label="Quitar pelicula">✕</button>
                </div>
              }
              @if (detalles.errors?.['repetido']; as msg) { <span class="error-campo">{{ msg }}</span> }
              <button class="btn btn-linea btn-chico agregar" type="button" (click)="agregarFila()" [disabled]="detalles.length >= maxPeliculas">+ Agregar otra película</button>
            </fieldset>
          </div>

          <div class="dialogo-pie">
            <button class="btn btn-linea" type="button" (click)="cerrar()">Cancelar</button>
            <button class="btn" type="submit" [disabled]="form.invalid || guardando()">{{ guardando() ? 'Guardando…' : 'Guardar reserva' }}</button>
          </div>
        </form>
      </div>
    }
  `,
  styles: `
    fieldset { border: 1px solid var(--borde); border-radius: 10px; padding: .8rem 1rem 1rem; margin: 0; display: flex; flex-direction: column; gap: .6rem; }
    legend { font-weight: 600; font-size: .88rem; color: var(--texto-2); padding: 0 .3rem; }
    .fila-detalle { display: grid; grid-template-columns: 1fr 90px auto; gap: .6rem; align-items: start; }
    .agregar { align-self: flex-start; }
  `,
})
export class ReservasComponent implements OnInit {
  private readonly reservaService = inject(ReservaService);
  private readonly clienteService = inject(ClienteService);
  private readonly peliculaService = inject(PeliculaService);
  private readonly avisos = inject(Notificaciones);
  private readonly fb = inject(FormBuilder);

  readonly plazo = PLAZO_MAXIMO;
  readonly maxPeliculas = MAX_PELICULAS;
  readonly manana = hoyMas(1);
  readonly limite = hoyMas(PLAZO_MAXIMO);

  readonly reservas = signal<Reserva[]>([]);
  readonly clientes = signal<Cliente[]>([]);
  readonly peliculas = signal<Pelicula[]>([]);
  readonly dialogo = signal(false);
  readonly guardando = signal(false);
  readonly devolviendo = signal<number | null>(null);
  readonly errorGeneral = signal<string | null>(null);

  readonly filtroEstado = new FormControl('ACTIVA', { nonNullable: true });

  readonly form = this.fb.group({
    clienteId: [null as number | null, Validators.required],
    fechaFuncion: [hoyMas(14), [Validators.required, fechaEntreMananaY(PLAZO_MAXIMO)]],
    detalles: this.fb.array([this.nuevaFila()], [Validators.required, Validators.maxLength(MAX_PELICULAS), peliculasSinRepetir]),
  });

  get detalles() {
    return this.form.controls.detalles;
  }

  ngOnInit(): void {
    this.cargar();
    this.filtroEstado.valueChanges.subscribe(() => this.cargar());
  }

  private nuevaFila() {
    return this.fb.group({
      peliculaId: [null as number | null, Validators.required],
      cantidad: [1 as number | null, [Validators.required, Validators.min(1), Validators.max(5)]],
    });
  }

  cargar(): void {
    this.reservaService.listar(this.filtroEstado.value).subscribe({
      next: p => this.reservas.set(p),
      error: (e: HttpErrorResponse) => this.avisos.error(mensajeError(e)),
    });
  }

  agregarFila(): void {
    if (this.detalles.length < MAX_PELICULAS) this.detalles.push(this.nuevaFila());
  }

  quitarFila(i: number): void {
    if (this.detalles.length > 1) this.detalles.removeAt(i);
  }

  abrirNuevo(): void {
    // Primero el reset (dejaría en null las filas existentes) y después las filas nuevas con cantidad 1.
    this.form.reset({ clienteId: null, fechaFuncion: hoyMas(14) });
    this.detalles.clear();
    this.detalles.push(this.nuevaFila());
    this.errorGeneral.set(null);
    // Los selects muestran los datos del momento (boletos disponibles al día).
    forkJoin({ clientes: this.clienteService.listar(), peliculas: this.peliculaService.todos() }).subscribe({
      next: r => {
        this.clientes.set(r.clientes);
        this.peliculas.set(r.peliculas);
        this.dialogo.set(true);
      },
      error: (e: HttpErrorResponse) => this.avisos.error(mensajeError(e)),
    });
  }

  cerrar(): void {
    if (!this.guardando()) this.dialogo.set(false);
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.guardando.set(true);
    this.errorGeneral.set(null);
    this.reservaService.registrar({
      clienteId: v.clienteId!,
      fechaFuncion: v.fechaFuncion!,
      detalles: v.detalles.map(d => ({ peliculaId: d.peliculaId!, cantidad: d.cantidad! })),
    }).subscribe({
      next: p => {
        this.guardando.set(false);
        this.dialogo.set(false);
        this.avisos.ok(`Reserva #${p.id} registrado para ${p.clienteNombre}.`);
        this.cargar();
      },
      error: (e: HttpErrorResponse) => {
        this.guardando.set(false);
        this.errorGeneral.set(aplicarErroresServidor(this.form, e));
      },
    });
  }

  cancelar(p: Reserva): void {
    this.devolviendo.set(p.id);
    this.reservaService.cancelar(p.id).subscribe({
      next: r => {
        this.devolviendo.set(null);
        this.avisos.ok(r.recargo > 0 ? `Cancelación tardía: recargo de $${Number(r.recargo).toFixed(2)}.` : 'Cancelación registrada sin recargo.');
        this.cargar();
      },
      error: (e: HttpErrorResponse) => {
        this.devolviendo.set(null);
        this.avisos.error(mensajeError(e));
      },
    });
  }
}
