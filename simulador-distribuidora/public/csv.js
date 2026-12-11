// Lectura de CSV (RFC 4180) con detección de separador y número de línea por fila.

export const COLUMNAS = [
  { campo: 'codigo', obligatoria: true, alias: ['codigo', 'codigo13'] },
  { campo: 'titulo', obligatoria: true, alias: ['titulo', 'title'] },
  { campo: 'director', obligatoria: true, alias: ['director', 'author'] },
  { campo: 'nacionalidadDirector', obligatoria: false, alias: ['nacionalidaddirector', 'nacionalidad', 'pais'] },
  { campo: 'anioEstreno', obligatoria: true, alias: ['anioestreno', 'anio', 'ano', 'year'] },
  { campo: 'genero', obligatoria: true, alias: ['genero', 'categoria'] },
  { campo: 'precioEntrada', obligatoria: true, alias: ['precioentrada', 'precio', 'valor'] },
  { campo: 'boletos', obligatoria: true, alias: ['boletos', 'cantidad', 'copias'] },
];

/** UTF-8 y, si no lo es, Windows-1252 (lo que suele guardar Excel en español). */
export function decodificar(buffer) {
  try {
    return new TextDecoder('utf-8', { fatal: true }).decode(buffer);
  } catch {
    return new TextDecoder('windows-1252').decode(buffer);
  }
}

const normalizar = (t) => t.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().replace(/[^a-z0-9]/g, '');

function detectarSeparador(texto) {
  const conteo = { ',': 0, ';': 0, '\t': 0 };
  let comillas = false;
  for (const c of texto) {
    if (c === '"') comillas = !comillas;
    else if (!comillas && c === '\n') break;
    else if (!comillas && c in conteo) conteo[c]++;
  }
  const [mejor, veces] = Object.entries(conteo).sort((a, b) => b[1] - a[1])[0];
  return veces > 0 ? mejor : ',';
}

/** Devuelve { peliculas: [{fila, ...campos}], faltantes: [], separador } */
export function leerCsv(textoOriginal) {
  const t = textoOriginal.replace(/^﻿/, '');
  const sep = detectarSeparador(t);
  const registros = [];
  let campo = '', fila = [], comillas = false, linea = 1, inicio = 1;

  const cerrar = () => {
    fila.push(campo);
    if (fila.some((v) => v.trim() !== '')) registros.push({ linea: inicio, valores: fila });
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

  const [encabezado, ...filas] = registros;
  if (!encabezado) throw new Error('El archivo está vacío.');
  const nombres = encabezado.valores.map((v) => normalizar(v.trim()));
  const posiciones = {};
  const faltantes = [];
  for (const col of COLUMNAS) {
    posiciones[col.campo] = nombres.findIndex((n) => col.alias.includes(n));
    if (posiciones[col.campo] === -1 && col.obligatoria) faltantes.push(col.campo);
  }
  const peliculas = filas.map((f) => {
    const pelicula = { fila: f.linea };
    for (const col of COLUMNAS) {
      const p = posiciones[col.campo];
      pelicula[col.campo] = p >= 0 ? (f.valores[p] ?? '').trim() : '';
    }
    return pelicula;
  });
  return { peliculas, faltantes, separador: sep === '\t' ? 'tabulación' : sep };
}

export function escribirCsv(filas) {
  const celda = (v) => (/[",;\r\n]/.test(String(v)) ? `"${String(v).replace(/"/g, '""')}"` : String(v));
  return '﻿' + filas.map((f) => f.map(celda).join(',')).join('\r\n') + '\r\n';
}
