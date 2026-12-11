import { HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { ErrorCampoComponent } from '../compartido/error-campo.component';
import { Notificaciones } from '../compartido/notificaciones';
import { DirectorService, PeliculaService, ReservaService } from '../core/api.service';
import { aplicarErroresServidor, mensajeError } from '../core/errores';
import { Director, GENEROS, Pelicula, PeliculaRequest, nombreGenero } from '../core/modelos';
import { codigo13, normalizarCodigo } from '../core/validadores';

@Component({
  selector: 'app-peliculas',
  imports: [ReactiveFormsModule, ErrorCampoComponent, CurrencyPipe],
  template: `
    <header class="cabecera-pagina">
      <div>
        <h1>Cartelera</h1>
        <p>Películas en exhibición y boletos a la venta. Las películas con la etiqueta <span class="etiqueta etq-azul">Distribuidora</span> llegaron por SOAP.</p>
      </div>
      <button class="btn" type="button" (click)="abrirNuevo()">+ Nueva película</button>
    </header>

    <section class="cifras">
      <div class="cifra" style="--c: var(--acento)"><strong>{{ total() }}</strong><span>títulos en la cartelera</span></div>
      <div class="cifra" style="--c: var(--verde)"><strong>{{ resumen().disponibles }}</strong><span>boletos disponibles</span></div>
      <div class="cifra" style="--c: var(--azul)"><strong>{{ resumen().activos }}</strong><span>reservas activas</span></div>
      <div class="cifra" style="--c: var(--rojo)"><strong>{{ resumen().vencidas }}</strong><span>funciones pasadas</span></div>
    </section>

    <div class="barra-filtros filtros">
      <input type="search" [formControl]="busqueda" placeholder="Buscar por título, código o director…" aria-label="Buscar">
      <select [formControl]="filtroGenero" aria-label="Filtrar por género">
        <option value="">Todos los géneros</option>
        @for (g of generos; track g.valor) { <option [value]="g.valor">{{ g.nombre }}</option> }
      </select>
    </div>

    <section class="estante">
      @for (l of peliculas(); track l.id) {
        <article class="pelicula tarjeta">
          <div class="portada" [style.background]="portada(l.genero)">
            <span class="genero">{{ nombreGenero(l.genero) }}</span>
            <span class="anio">{{ l.anioEstreno }}</span>
            <strong>{{ l.titulo }}</strong>
            <small>{{ l.directorNombre }}</small>
          </div>
          <div class="cuerpo">
            <div class="fila">
              <span class="mono secundario">{{ l.codigo }}</span>
              @if (l.origen === 'DISTRIBUIDORA') { <span class="etiqueta etq-azul">Distribuidora</span> }
            </div>
            <div class="fila secundario">
              <span>Estreno {{ l.anioEstreno }}</span>
              <span class="precio">🎟 Entrada {{ l.precioEntrada | currency:'USD':'symbol':'1.2-2' }}</span>
            </div>
            <div class="stock">
              <div class="barra-stock"><div [style.width.%]="l.boletosTotal ? (l.boletosDisponibles / l.boletosTotal) * 100 : 0"
                   [class.agotado]="l.boletosDisponibles === 0"></div></div>
              <span [class.texto-rojo]="l.boletosDisponibles === 0">{{ l.boletosDisponibles }} de {{ l.boletosTotal }} disponibles</span>
            </div>
            <div class="acciones">
              <button class="btn btn-linea btn-chico" type="button" (click)="abrirEdicion(l)">Editar</button>
              <button class="btn btn-peligro btn-chico" type="button" (click)="confirmarBorrado.set(l)">Eliminar</button>
            </div>
          </div>
        </article>
      } @empty {
        <div class="vacio tarjeta">{{ cargando() ? 'Cargando…' : 'No hay películas que coincidan con la búsqueda.' }}</div>
      }
    </section>

    <footer class="paginacion">
      <span>Página {{ pagina() + 1 }} de {{ paginas() }} · {{ total() }} {{ total() === 1 ? 'película' : 'películas' }}</span>
      <div>
        <button class="btn btn-linea btn-chico" type="button" [disabled]="pagina() === 0" (click)="irA(pagina() - 1)">← Anterior</button>
        <button class="btn btn-linea btn-chico" type="button" [disabled]="pagina() + 1 >= paginas()" (click)="irA(pagina() + 1)">Siguiente →</button>
      </div>
    </footer>

    <!-- ============ Formulario crear / editar ============ -->
    @if (dialogo()) {
      <div class="velo" (click)="cerrar()">
        <form class="dialogo" [formGroup]="form" (ngSubmit)="guardar()" (click)="$event.stopPropagation()" novalidate>
          <div class="dialogo-cabecera">
            <div>
              <h2>{{ editando() ? 'Editar pelicula' : 'Nueva película' }}</h2>
              <p class="secundario">Los campos con * son obligatorios.</p>
            </div>
            <button class="cerrar" type="button" (click)="cerrar()" aria-label="Cerrar">×</button>
          </div>

          <div class="dialogo-cuerpo">
            @if (errorGeneral()) { <div class="aviso aviso-error" role="alert">{{ errorGeneral() }}</div> }

            <div class="rejilla">
              <div class="campo">
                <label for="codigo">código EAN-13 *</label>
                <input id="codigo" formControlName="codigo" placeholder="9789978670019" [class.invalido]="invalido('codigo')">
                <app-error-campo [control]="form.controls.codigo" nombre="El código" />
              </div>
              <div class="campo">
                <label for="directorId">Director *</label>
                <select id="directorId" formControlName="directorId" [class.invalido]="invalido('directorId')">
                  <option [ngValue]="null" disabled>Elige un director…</option>
                  @for (a of directores(); track a.id) { <option [ngValue]="a.id">{{ a.nombre }}</option> }
                </select>
                <app-error-campo [control]="form.controls.directorId" nombre="El director" />
              </div>
              <div class="campo ancho">
                <label for="titulo">Título *</label>
                <input id="titulo" formControlName="titulo" [class.invalido]="invalido('titulo')">
                <app-error-campo [control]="form.controls.titulo" nombre="El título" />
              </div>
              <div class="campo">
                <label for="genero">Género *</label>
                <select id="genero" formControlName="genero" [class.invalido]="invalido('genero')">
                  <option value="" disabled>Elige un género…</option>
                  @for (g of generos; track g.valor) { <option [value]="g.valor">{{ g.nombre }}</option> }
                </select>
                <app-error-campo [control]="form.controls.genero" nombre="El género" />
              </div>
              <div class="campo">
                <label for="anio">Año de estreno *</label>
                <input id="anio" type="number" formControlName="anioEstreno" [class.invalido]="invalido('anioEstreno')">
                <app-error-campo [control]="form.controls.anioEstreno" nombre="El año" />
              </div>
              <div class="campo">
                <label for="precio">Precio de la entrada (USD) *</label>
                <input id="precio" type="number" step="0.01" formControlName="precioEntrada" [class.invalido]="invalido('precioEntrada')">
                <app-error-campo [control]="form.controls.precioEntrada" nombre="El precio" />
              </div>
              <div class="campo">
                <label for="boletos">Boletos *</label>
                <input id="boletos" type="number" formControlName="boletosTotal" [class.invalido]="invalido('boletosTotal')">
                <app-error-campo [control]="form.controls.boletosTotal" nombre="Los boletos" />
                @if (editando(); as l) {
                  <span class="ayuda">Reservados ahora: {{ l.boletosTotal - l.boletosDisponibles }}</span>
                }
              </div>
            </div>
          </div>

          <div class="dialogo-pie">
            <button class="btn btn-linea" type="button" (click)="cerrar()">Cancelar</button>
            <button class="btn" type="submit" [disabled]="form.invalid || guardando()">
              {{ guardando() ? 'Guardando…' : 'Guardar' }}
            </button>
          </div>
        </form>
      </div>
    }

    <!-- ============ Confirmar borrado ============ -->
    @if (confirmarBorrado(); as l) {
      <div class="velo" (click)="confirmarBorrado.set(null)">
        <div class="dialogo" style="width:min(440px,100%)" (click)="$event.stopPropagation()">
          <div class="dialogo-cabecera"><h2>¿Eliminar «{{ l.titulo }}»?</h2></div>
          <div class="dialogo-cuerpo"><p>Esta acción no se puede deshacer. Una película con reservas registradas no se puede eliminar.</p></div>
          <div class="dialogo-pie">
            <button class="btn btn-linea" type="button" (click)="confirmarBorrado.set(null)">Cancelar</button>
            <button class="btn btn-peligro" type="button" (click)="eliminar(l)">Eliminar</button>
          </div>
        </div>
      </div>
    }
  `,
  styles: `
    .filtros { margin-bottom: 1.1rem; }
    .estante { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 1.2rem; }
    .estante > .vacio { grid-column: 1 / -1; }
    .pelicula { overflow: hidden; display: flex; flex-direction: column; transition: transform .15s, border-color .15s; }
    .pelicula:hover { transform: translateY(-4px); border-color: rgba(245, 197, 66, .55); box-shadow: 0 14px 34px rgba(0, 0, 0, .5), 0 0 0 1px rgba(245, 197, 66, .2); }
    .portada { height: 290px; overflow: hidden; padding: 1rem 1.1rem; display: flex; flex-direction: column; justify-content: flex-end; gap: .2rem; position: relative; }
    .portada::before { content: ''; position: absolute; inset: 0; background: radial-gradient(circle at 70% 25%, rgba(255, 255, 255, .22), transparent 45%), linear-gradient(to top, rgba(0, 0, 0, .85) 0%, rgba(0, 0, 0, .15) 55%, transparent 100%); }
    .portada::after { content: ''; position: absolute; left: 0; right: 0; top: 0; height: 12px; background: repeating-linear-gradient(90deg, rgba(0, 0, 0, .55) 0 8px, transparent 8px 14px); }
    .portada > * { position: relative; z-index: 1; }
    .portada .anio { position: absolute; top: 1.4rem; left: .9rem; font-family: var(--titulo); font-size: 1.1rem; letter-spacing: .08em; color: rgba(255, 255, 255, .85); }
    .precio { color: var(--dorado); font-weight: 600; }
    .portada .genero { position: absolute; top: 1.4rem; right: .9rem; font-size: .68rem; font-weight: 700; text-transform: uppercase; letter-spacing: .08em; background: rgba(0, 0, 0, .25); color: #fff; padding: .15rem .5rem; border-radius: 999px; }
    .portada strong { color: #fff; font-family: var(--titulo); font-weight: 400; font-size: 1.9rem; letter-spacing: .04em; line-height: 1; text-transform: uppercase; text-shadow: 0 1px 8px rgba(0, 0, 0, .3); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
    .portada small { color: rgba(255, 255, 255, .82); font-size: .82rem; }
    .cuerpo { padding: .9rem 1.1rem 1rem; display: flex; flex-direction: column; gap: .55rem; flex: 1; }
    .fila { display: flex; justify-content: space-between; align-items: center; gap: .5rem; }
    .stock { display: flex; flex-direction: column; gap: .3rem; font-size: .8rem; color: var(--texto-2); }
    .barra-stock { height: 6px; background: var(--panel-3); border-radius: 999px; overflow: hidden; }
    .barra-stock div { height: 100%; background: linear-gradient(90deg, var(--dorado), #f59e0b); border-radius: 999px; }
    .barra-stock div.agotado { background: var(--rojo); }
    .texto-rojo { color: var(--rojo); }
    .acciones { margin-top: auto; padding-top: .3rem; justify-content: flex-start; }
  `,
})
export class PeliculasComponent implements OnInit {
  private readonly peliculaService = inject(PeliculaService);
  private readonly directorService = inject(DirectorService);
  private readonly avisos = inject(Notificaciones);
  private readonly reservaService = inject(ReservaService);

  readonly generos = GENEROS;
  readonly nombreGenero = nombreGenero;
  readonly tamano = 8;

  readonly peliculas = signal<Pelicula[]>([]);
  readonly directores = signal<Director[]>([]);
  readonly total = signal(0);
  readonly pagina = signal(0);
  readonly cargando = signal(true);
  readonly resumen = signal({ disponibles: 0, activos: 0, vencidas: 0 });

  readonly dialogo = signal(false);
  readonly editando = signal<Pelicula | null>(null);
  readonly guardando = signal(false);
  readonly errorGeneral = signal<string | null>(null);
  readonly confirmarBorrado = signal<Pelicula | null>(null);

  readonly busqueda = new FormControl('', { nonNullable: true });
  readonly filtroGenero = new FormControl('', { nonNullable: true });

  private readonly anioActual = new Date().getFullYear();

  readonly form = inject(FormBuilder).group({
    codigo: ['', [Validators.required, codigo13]],
    titulo: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(200)]],
    directorId: [null as number | null, Validators.required],
    anioEstreno: [null as number | null, [Validators.required, Validators.min(1888), Validators.max(this.anioActual)]],
    genero: ['', Validators.required],
    precioEntrada: [null as number | null, [Validators.required, Validators.min(0), Validators.max(9999.99)]],
    boletosTotal: [1 as number | null, [Validators.required, Validators.min(0), Validators.max(1000)]],
  });

  ngOnInit(): void {
    this.cargar();
    this.cargarResumen();
    this.directorService.listar().subscribe({ next: a => this.directores.set(a) });
    this.busqueda.valueChanges.pipe(debounceTime(300), distinctUntilChanged()).subscribe(() => this.irA(0));
    this.filtroGenero.valueChanges.subscribe(() => this.irA(0));
  }

  /** Cifras de arriba: boletos disponibles (hasta 100 títulos) y reservas activas o vencidas. */
  cargarResumen(): void {
    this.peliculaService.todos().subscribe({
      next: l => this.resumen.update(r => ({ ...r, disponibles: l.reduce((s, x) => s + x.boletosDisponibles, 0) })),
    });
    this.reservaService.listar('ACTIVA').subscribe({
      next: p => this.resumen.update(r => ({ ...r, activos: p.length, vencidas: p.filter(x => x.vencida).length })),
    });
  }

  /** Color de la "portada" según el género. */
  portada(genero: string): string {
    const colores: Record<string, [string, string]> = {
      DRAMA: ['#7c3aed', '#4f46e5'], COMEDIA: ['#db2777', '#9333ea'], ROMANCE: ['#e11d48', '#be185d'],
      DOCUMENTAL: ['#0891b2', '#2563eb'], ACCION: ['#b45309', '#9a3412'], CIENCIA_FICCION: ['#059669', '#0d9488'],
      ANIMACION: ['#f59e0b', '#ea580c'], TERROR: ['#1f2937', '#7f1d1d'],
    };
    const [a, b] = colores[genero] ?? ['#475569', '#334155'];
    return `linear-gradient(135deg, ${a}, ${b})`;
  }

  paginas(): number {
    return Math.max(1, Math.ceil(this.total() / this.tamano));
  }

  irA(p: number): void {
    this.pagina.set(p);
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.peliculaService.listar(this.busqueda.value, this.filtroGenero.value, this.pagina(), this.tamano).subscribe({
      next: r => {
        this.peliculas.set(r.contenido);
        this.total.set(r.total);
        this.cargando.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.cargando.set(false);
        this.avisos.error(mensajeError(e));
      },
    });
  }

  invalido(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  abrirNuevo(): void {
    this.editando.set(null);
    this.form.reset({ codigo: '', titulo: '', directorId: null, anioEstreno: null, genero: '', precioEntrada: null, boletosTotal: 1 });
    this.errorGeneral.set(null);
    this.dialogo.set(true);
  }

  abrirEdicion(l: Pelicula): void {
    this.editando.set(l);
    this.form.reset({
      codigo: l.codigo, titulo: l.titulo, directorId: l.directorId, anioEstreno: l.anioEstreno,
      genero: l.genero, precioEntrada: l.precioEntrada, boletosTotal: l.boletosTotal,
    });
    this.errorGeneral.set(null);
    this.dialogo.set(true);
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
    const datos: PeliculaRequest = {
      codigo: normalizarCodigo(v.codigo ?? ''),
      titulo: (v.titulo ?? '').trim(),
      directorId: v.directorId!,
      anioEstreno: v.anioEstreno!,
      genero: v.genero ?? '',
      precioEntrada: v.precioEntrada!,
      boletosTotal: v.boletosTotal!,
    };
    const actual = this.editando();
    const peticion = actual ? this.peliculaService.actualizar(actual.id, datos) : this.peliculaService.crear(datos);
    this.guardando.set(true);
    this.errorGeneral.set(null);
    peticion.subscribe({
      next: l => {
        this.guardando.set(false);
        this.dialogo.set(false);
        this.avisos.ok(actual ? `Se guardaron los cambios de «${l.titulo}».` : `«${l.titulo}» se agregó a la cartelera.`);
        this.cargar();
        this.cargarResumen();
      },
      error: (e: HttpErrorResponse) => {
        this.guardando.set(false);
        this.errorGeneral.set(aplicarErroresServidor(this.form, e));
      },
    });
  }

  eliminar(l: Pelicula): void {
    this.peliculaService.eliminar(l.id).subscribe({
      next: () => {
        this.confirmarBorrado.set(null);
        this.avisos.ok(`«${l.titulo}» se eliminó.`);
        if (this.peliculas().length === 1 && this.pagina() > 0) this.pagina.update(p => p - 1);
        this.cargar();
        this.cargarResumen();
      },
      error: (e: HttpErrorResponse) => {
        this.confirmarBorrado.set(null);
        this.avisos.error(mensajeError(e));
      },
    });
  }
}
