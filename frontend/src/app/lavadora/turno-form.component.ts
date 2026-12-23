import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, OnInit, afterNextRender, inject, input, output, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { ErrorCampoComponent } from '../compartido/error-campo.component';
import { aplicarErroresServidor, mensajeError } from '../core/errores';
import { Bahia, EstadoTurno, Turno } from './turno.modelo';
import { TurnoService } from './turno.service';

/** Como Validators.pattern, pero con un mensaje propio para el usuario. */
function formato(expresion: RegExp, mensaje: string): ValidatorFn {
  return (c: AbstractControl) => (!c.value || expresion.test(String(c.value).trim()) ? null : { formato: mensaje });
}

/** Fecha y hora local en el formato de <input type="datetime-local">: 2026-12-23T09:30 */
function ahora(): string {
  const d = new Date();
  return new Date(d.getTime() - d.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}

/** Formulario reactivo de turnos: sin [turno] registra uno nuevo; con [turno] lo edita. */
@Component({
  selector: 'app-turno-form',
  imports: [ReactiveFormsModule, ErrorCampoComponent, CurrencyPipe],
  host: { '(document:keydown.escape)': 'cerrar()' },
  template: `
    <div class="velo">
      <form class="dialogo" [formGroup]="form" (ngSubmit)="guardar()" novalidate role="dialog" aria-modal="true" aria-labelledby="titulo-form">
        <div class="dialogo-cabecera">
          <div>
            <h2 id="titulo-form">{{ turno() ? 'Editar turno ' + turno()!.codigo : 'Registrar turno' }}</h2>
            <p class="secundario">Los campos con <span class="obligatorio">*</span> son obligatorios.</p>
          </div>
          <button class="cerrar" type="button" (click)="cerrar()" aria-label="Cerrar">×</button>
        </div>

        <div class="dialogo-cuerpo">
          @if (errorGeneral()) { <div class="aviso aviso-error" role="alert">{{ errorGeneral() }}</div> }

          <div class="rejilla">
            <div class="campo">
              <label for="codigo">Código <span class="obligatorio">*</span></label>
              <input #primero id="codigo" class="mono" formControlName="codigo" maxlength="8" placeholder="LVD-0001" autocomplete="off"
                     (input)="aMayusculas('codigo')" [class.invalido]="mal('codigo')">
              <app-error-campo [control]="form.controls.codigo" nombre="El código" />
            </div>
            <div class="campo">
              <label for="placa">Placa <span class="obligatorio">*</span></label>
              <input id="placa" class="mono" formControlName="placa" maxlength="8" placeholder="AAA-1234" autocomplete="off"
                     (input)="aMayusculas('placa')" [class.invalido]="mal('placa')">
              <app-error-campo [control]="form.controls.placa" nombre="La placa" />
            </div>
            <div class="campo ancho">
              <label for="cliente">Nombre del cliente <span class="obligatorio">*</span></label>
              <input id="cliente" formControlName="clienteNombre" maxlength="120" autocomplete="off" [class.invalido]="mal('clienteNombre')">
              <app-error-campo [control]="form.controls.clienteNombre" nombre="El nombre" />
            </div>
            <div class="campo">
              <label for="ingreso">Fecha de ingreso <span class="obligatorio">*</span></label>
              <input id="ingreso" type="datetime-local" max="9999-12-31T23:59" formControlName="fechaIngreso" [class.invalido]="mal('fechaIngreso')">
              <app-error-campo [control]="form.controls.fechaIngreso" nombre="La fecha de ingreso" />
            </div>
            <div class="campo">
              <label for="minutos">Minutos <span class="obligatorio">*</span></label>
              <input id="minutos" type="number" min="10" max="240" step="1" formControlName="minutos" [class.invalido]="mal('minutos')">
              <app-error-campo [control]="form.controls.minutos" nombre="El tiempo en minutos" />
            </div>
            <div class="campo">
              <label for="bahia">Bahía <span class="obligatorio">*</span></label>
              <select id="bahia" formControlName="bahiaId" [class.invalido]="mal('bahiaId')">
                <option [ngValue]="null" disabled>Elige una bahía…</option>
                @for (b of bahias(); track b.id) {
                  <option [ngValue]="b.id">{{ b.nombre }} ({{ b.tarifa | currency:'USD':'symbol':'1.2-2' }}){{ ocupadas().has(b.id) ? ' · ocupada' : '' }}</option>
                }
              </select>
              <app-error-campo [control]="form.controls.bahiaId" nombre="La bahía" />
            </div>
            <div class="campo">
              <label for="estado">Estado <span class="obligatorio">*</span></label>
              <select id="estado" formControlName="estado">
                <option value="EN_PROCESO">En proceso</option>
                <option value="TERMINADO">Terminado</option>
              </select>
            </div>
          </div>
        </div>

        <div class="dialogo-pie">
          <button class="btn btn-linea" type="button" (click)="cerrar()">Cancelar</button>
          <button class="btn" type="submit" [disabled]="form.invalid || guardando()">{{ guardando() ? 'Guardando…' : 'Guardar' }}</button>
        </div>
      </form>
    </div>
  `,
})
export class TurnoFormComponent implements OnInit {
  private readonly turnoService = inject(TurnoService);

  readonly turno = input<Turno | null>(null);
  readonly bahias = input.required<Bahia[]>();
  /** Ids de las bahías con un turno en proceso: solo es una ayuda visual, la regla la aplica el backend. */
  readonly ocupadas = input.required<Set<number>>();
  readonly guardado = output<Turno>();
  readonly cerrado = output<void>();

  private readonly primero = viewChild.required<ElementRef<HTMLInputElement>>('primero');
  readonly guardando = signal(false);
  readonly errorGeneral = signal<string | null>(null);

  readonly form = inject(FormBuilder).group({
    codigo: ['', [Validators.required, formato(/^LVD-\d{4}$/, 'Usa el formato LVD-0001.')]],
    placa: ['', [Validators.required, formato(/^[A-Z]{3}-\d{4}$/, 'Usa el formato AAA-1234: 3 letras, guion y 4 números.')]],
    clienteNombre: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120),
      formato(/^[\p{L} .'-]{2,}$/u, 'Escribe al menos 2 letras; solo se admiten letras, espacios, puntos y guiones.')]],
    fechaIngreso: [ahora(), Validators.required],
    minutos: [null as number | null, [Validators.required, Validators.min(10), Validators.max(240),
      formato(/^\d+$/, 'Escribe un número entero de minutos.')]],
    estado: ['EN_PROCESO' as EstadoTurno, Validators.required],
    bahiaId: [null as number | null, Validators.required],
  });

  constructor() {
    afterNextRender(() => this.primero().nativeElement.focus());
    this.form.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => this.errorGeneral.set(null));
    // El 409 de bahía ocupada queda marcado en "bahiaId", pero también se resuelve cambiando el estado:
    // se vuelve a validar la bahía para que ese error no deje el botón Guardar bloqueado.
    this.form.controls.estado.valueChanges.pipe(takeUntilDestroyed())
      .subscribe(() => this.form.controls.bahiaId.updateValueAndValidity());
  }

  ngOnInit(): void {
    const t = this.turno();
    if (t) this.form.patchValue({ ...t, fechaIngreso: t.fechaIngreso.slice(0, 16) });
  }

  mal(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  aMayusculas(campo: 'codigo' | 'placa'): void {
    const c = this.form.controls[campo];
    c.setValue((c.value ?? '').toUpperCase());
  }

  cerrar(): void {
    if (!this.guardando()) this.cerrado.emit();
  }

  guardar(): void {
    if (this.form.invalid || this.guardando()) return;
    const v = this.form.getRawValue();
    const datos = {
      codigo: v.codigo!.trim(), placa: v.placa!.trim(), clienteNombre: v.clienteNombre!.trim(),
      fechaIngreso: v.fechaIngreso!, minutos: v.minutos!, estado: v.estado!, bahiaId: v.bahiaId!,
    };
    const editado = this.turno();
    this.guardando.set(true);
    (editado ? this.turnoService.actualizar(editado.id, datos) : this.turnoService.crear(datos)).subscribe({
      next: t => this.guardado.emit(t),
      error: (e: HttpErrorResponse) => {
        this.guardando.set(false);
        // Cada error 400/409 del backend se pinta en su campo y el mensaje general, arriba.
        this.errorGeneral.set(aplicarErroresServidor(this.form, e) ?? mensajeError(e));
      },
    });
  }
}
