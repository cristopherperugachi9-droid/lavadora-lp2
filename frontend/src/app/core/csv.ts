/** Lectura de CSV (RFC 4180): comillas, separador , ; o tabulación, y número de línea de cada fila. */

export interface Columna {
  campo: string;
  obligatoria: boolean;
  /** Nombres aceptados en el encabezado (sin tildes, minúsculas, sin espacios ni guiones). */
  alias: string[];
}

export const COLUMNAS_PELICULA: Columna[] = [
  { campo: 'codigo', obligatoria: true, alias: ['codigo', 'codigo13'] },
  { campo: 'titulo', obligatoria: true, alias: ['titulo', 'title'] },
  { campo: 'director', obligatoria: true, alias: ['director', 'directora'] },
  { campo: 'nacionalidadDirector', obligatoria: false, alias: ['nacionalidaddirector', 'nacionalidad', 'pais'] },
  { campo: 'anioEstreno', obligatoria: true, alias: ['anioestreno', 'anio', 'ano', 'year'] },
  { campo: 'genero', obligatoria: true, alias: ['genero', 'categoria'] },
  { campo: 'precioEntrada', obligatoria: true, alias: ['precioentrada', 'precio', 'valor'] },
  { campo: 'boletos', obligatoria: true, alias: ['boletos', 'boletostotal', 'cantidad', 'asientos'] },
];

export const COLUMNAS_CLIENTE: Columna[] = [
  { campo: 'cedula', obligatoria: true, alias: ['cedula', 'ci', 'identificacion'] },
  { campo: 'nombre', obligatoria: true, alias: ['nombre', 'nombres'] },
  { campo: 'apellido', obligatoria: true, alias: ['apellido', 'apellidos'] },
  { campo: 'correo', obligatoria: true, alias: ['correo', 'email', 'mail'] },
  { campo: 'telefono', obligatoria: false, alias: ['telefono', 'celular', 'movil'] },
];

export const COLUMNAS_DIRECTOR: Columna[] = [
  { campo: 'nombre', obligatoria: true, alias: ['nombre', 'director', 'nombredirector'] },
  { campo: 'nacionalidad', obligatoria: true, alias: ['nacionalidad', 'pais'] },
];

/** Cada fila es una línea de reserva_detalle; las filas con el mismo código forman una reserva. */
export const COLUMNAS_RESERVA: Columna[] = [
  { campo: 'codigo', obligatoria: true, alias: ['codigo', 'reserva', 'grupo'] },
  { campo: 'cedulaCliente', obligatoria: true, alias: ['cedulacliente', 'cedula', 'cliente'] },
  { campo: 'fechaFuncion', obligatoria: true, alias: ['fechafuncion', 'funcion', 'fecha'] },
  { campo: 'codigoPelicula', obligatoria: true, alias: ['codigopelicula', 'pelicula'] },
  { campo: 'cantidad', obligatoria: true, alias: ['cantidad', 'boletos'] },
];

export const COLUMNAS_USUARIO: Columna[] = [
  { campo: 'cedula', obligatoria: true, alias: ['cedula', 'ci'] },
  { campo: 'nombre', obligatoria: true, alias: ['nombre', 'nombrecompleto'] },
  { campo: 'username', obligatoria: true, alias: ['username', 'usuario'] },
  { campo: 'password', obligatoria: true, alias: ['password', 'contrasena', 'clave'] },
  { campo: 'rol', obligatoria: false, alias: ['rol'] },
];

export type FilaCsv = { fila: number } & Record<string, string | number>;

export interface CsvLeido {
  filas: FilaCsv[];
  faltantes: string[];
  separador: string;
}

/** UTF-8 y, si no lo es, Windows-1252 (lo que suele guardar Excel en español). */
export function decodificar(buffer: ArrayBuffer): string {
  try {
    return new TextDecoder('utf-8', { fatal: true }).decode(buffer);
  } catch {
    return new TextDecoder('windows-1252').decode(buffer);
  }
}

const normalizar = (t: string) => t.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().replace(/[^a-z0-9]/g, '');

function detectarSeparador(texto: string): string {
  const conteo: Record<string, number> = { ',': 0, ';': 0, '\t': 0 };
  let comillas = false;
  for (const c of texto) {
    if (c === '"') comillas = !comillas;
    else if (!comillas && c === '\n') break;
    else if (!comillas && c in conteo) conteo[c]++;
  }
  const [mejor, veces] = Object.entries(conteo).sort((a, b) => b[1] - a[1])[0];
  return veces > 0 ? mejor : ',';
}

export function leerCsv(textoOriginal: string, columnas: Columna[]): CsvLeido {
  const t = textoOriginal.replace(/^﻿/, '');
  const sep = detectarSeparador(t);
  const registros: { linea: number; valores: string[] }[] = [];
  let campo = '';
  let fila: string[] = [];
  let comillas = false;
  let linea = 1;
  let inicio = 1;

  const cerrar = () => {
    fila.push(campo);
    if (fila.some(v => v.trim() !== '')) registros.push({ linea: inicio, valores: fila });
    fila = [];
    campo = '';
  };

  for (let i = 0; i < t.length; i++) {
    const c = t[i];
    if (comillas) {
      if (c === '"') {
        if (t[i + 1] === '"') { campo += '"'; i++; } else comillas = false;
      } else {
        if (c === '\n') linea++;
        campo += c;
      }
    } else if (c === '"' && campo === '') comillas = true;
    else if (c === sep) { fila.push(campo); campo = ''; }
    else if (c === '\n') { cerrar(); linea++; inicio = linea; }
    else if (c !== '\r') campo += c;
  }
  if (comillas) throw new Error(`Hay comillas sin cerrar a partir de la línea ${inicio}.`);
  if (campo !== '' || fila.length) cerrar();

  const [encabezado, ...resto] = registros;
  if (!encabezado) throw new Error('El archivo está vacío.');
  const nombres = encabezado.valores.map(v => normalizar(v.trim()));
  const posiciones: Record<string, number> = {};
  const faltantes: string[] = [];
  for (const col of columnas) {
    posiciones[col.campo] = nombres.findIndex(n => col.alias.includes(n));
    if (posiciones[col.campo] === -1 && col.obligatoria) faltantes.push(col.campo);
  }
  const filas = resto.map(f => {
    const r: FilaCsv = { fila: f.linea };
    for (const col of columnas) {
      const p = posiciones[col.campo];
      r[col.campo] = p >= 0 ? (f.valores[p] ?? '').trim() : '';
    }
    return r;
  });
  return { filas, faltantes, separador: sep === '\t' ? 'tabulación' : sep };
}

export function escribirCsv(filas: (string | number)[][]): string {
  const celda = (v: string | number) => (/[",;\r\n]/.test(String(v)) ? `"${String(v).replace(/"/g, '""')}"` : String(v));
  return '﻿' + filas.map(f => f.map(celda).join(',')).join('\r\n') + '\r\n';
}
