export type TipoObra = 'VIDEOJUEGO' | 'ANIME' | 'SERIE' | 'LIBRO';
export type SubtipoLibro = 'NOVELA' | 'MANGA' | 'COMIC';
export type EstadoObra = 'PENDIENTE' | 'EN_PROGRESO' | 'COMPLETADO' | 'ABANDONADO';

export interface Obra {
  id: number;
  titulo: string;
  tipo: TipoObra;
  subtipo: string | null;
  autor: string | null;
  anio: number | null;
  imagenUrl: string | null;
  unidad: string;
  totalUnidades: number | null;
  progresoActual: number;
  porcentajeProgreso: number | null;
  estado: EstadoObra;
  puntuacion: number | null;
  notasGenerales: string | null;
  creadoEn: string;
  actualizadoEn: string;
}

export interface CrearObraPayload {
  titulo: string;
  tipo: TipoObra;
  subtipo?: string | null;
  autor?: string | null;
  anio?: number | null;
  imagenUrl?: string | null;
  unidad?: string | null;
  totalUnidades?: number | null;
  progresoActual?: number;
  estado?: EstadoObra;
  puntuacion?: number | null;
  notasGenerales?: string | null;
}

export interface ActualizarObraPayload {
  estado?: EstadoObra;
  puntuacion?: number | null;
  notasGenerales?: string | null;
}

export interface RegistroAvance {
  id: number;
  obraId: number;
  cantidadAvanzada: number;
  nota: string | null;
  registradoEn: string;
}

export interface EstadisticaTipo {
  tipo: TipoObra;
  totalObras: number;
  completadas: number;
  promedioPuntuacion: number | null;
}

export interface ResultadoCatalogoExterno {
  titulo: string;
  tipo: TipoObra;
  subtipo: string | null;
  autor: string | null;
  anio: number | null;
  imagenUrl: string | null;
  totalSugerido: number | null;
  unidadSugerida: string;
  fuente: string;
}
