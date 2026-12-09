import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  ActualizarObraPayload,
  CrearObraPayload,
  EstadisticaTipo,
  EstadoObra,
  Obra,
  RegistroAvance,
  ResultadoCatalogoExterno,
  TipoObra
} from '../models/obra.model';

@Injectable({
  providedIn: 'root'
})
export class ObraService {
  private readonly apiBase = 'http://localhost:8080/api';

  constructor(private http: HttpClient) {}

  listar(filtros: {
    tipo?: TipoObra | '';
    subtipo?: string;
    estado?: EstadoObra | '';
    busqueda?: string;
  }): Observable<Obra[]> {
    let params = new HttpParams();

    if (filtros.tipo) params = params.set('tipo', filtros.tipo);
    if (filtros.subtipo) params = params.set('subtipo', filtros.subtipo);
    if (filtros.estado) params = params.set('estado', filtros.estado);
    if (filtros.busqueda?.trim()) params = params.set('busqueda', filtros.busqueda.trim());

    return this.http.get<Obra[]>(`${this.apiBase}/obras`, { params });
  }

  obtenerEstadisticas(): Observable<EstadisticaTipo[]> {
    return this.http.get<EstadisticaTipo[]>(`${this.apiBase}/obras/estadisticas`);
  }

  crear(payload: CrearObraPayload): Observable<Obra> {
    return this.http.post<Obra>(`${this.apiBase}/obras`, payload);
  }

  actualizar(id: number, payload: ActualizarObraPayload): Observable<Obra> {
    return this.http.patch<Obra>(`${this.apiBase}/obras/${id}`, payload);
  }

  registrarAvance(id: number, cantidadAvanzada: number, nota: string): Observable<Obra> {
    return this.http.post<Obra>(`${this.apiBase}/obras/${id}/avances`, {
      cantidadAvanzada,
      nota
    });
  }

  listarAvances(id: number): Observable<RegistroAvance[]> {
    return this.http.get<RegistroAvance[]>(`${this.apiBase}/obras/${id}/avances`);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiBase}/obras/${id}`);
  }

  buscarEnCatalogoExterno(
    tipo: TipoObra,
    q: string,
    subtipo?: string
  ): Observable<ResultadoCatalogoExterno[]> {
    let params = new HttpParams().set('tipo', tipo).set('q', q.trim());
    if (subtipo) params = params.set('subtipo', subtipo);

    return this.http.get<ResultadoCatalogoExterno[]>(`${this.apiBase}/catalogo/buscar`, { params });
  }
}
