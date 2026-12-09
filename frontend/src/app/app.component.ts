import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ObraService } from './services/obra.service';
import {
  EstadisticaTipo,
  EstadoObra,
  Obra,
  RegistroAvance,
  ResultadoCatalogoExterno,
  SubtipoLibro,
  TipoObra
} from './models/obra.model';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit {
  obras: Obra[] = [];
  estadisticas: EstadisticaTipo[] = [];
  cargando = false;
  mensajeError = '';
  mensajeExito = '';

  // Filtros activos
  filtroTipo: TipoObra | '' = '';
  filtroSubtipo = '';
  filtroEstado: EstadoObra | '' = '';
  filtroBusqueda = '';

  // Modal de crear obra + buscador externo
  modalCrearAbierto = false;
  formNuevaObra: FormGroup;
  busquedaExterna = '';
  resultadosExternos: ResultadoCatalogoExterno[] = [];
  buscandoExterno = false;

  // Modal de detalle / registrar avance / calificación
  obraSeleccionada: Obra | null = null;
  historialAvances: RegistroAvance[] = [];
  cargandoAvances = false;
  cantidadAvance = 1;
  notaAvance = '';
  puntuacionEdicion: number | null = null;
  estadoEdicion: EstadoObra = 'PENDIENTE';

  readonly tipos: { valor: TipoObra | ''; etiqueta: string }[] = [
    { valor: '', etiqueta: 'Todos' },
    { valor: 'VIDEOJUEGO', etiqueta: 'Videojuegos' },
    { valor: 'ANIME', etiqueta: 'Anime' },
    { valor: 'SERIE', etiqueta: 'Series' },
    { valor: 'LIBRO', etiqueta: 'Lectura' }
  ];

  readonly subtiposLibro: { valor: SubtipoLibro | ''; etiqueta: string }[] = [
    { valor: '', etiqueta: 'Toda la lectura' },
    { valor: 'NOVELA', etiqueta: 'Novelas / Libros' },
    { valor: 'MANGA', etiqueta: 'Manga' },
    { valor: 'COMIC', etiqueta: 'Cómic' }
  ];

  readonly estados: { valor: EstadoObra; etiqueta: string }[] = [
    { valor: 'PENDIENTE', etiqueta: 'Pendiente' },
    { valor: 'EN_PROGRESO', etiqueta: 'En progreso' },
    { valor: 'COMPLETADO', etiqueta: 'Completado' },
    { valor: 'ABANDONADO', etiqueta: 'Abandonado' }
  ];

  constructor(
    private obraService: ObraService,
    private fb: FormBuilder
  ) {
    this.formNuevaObra = this.fb.group({
      titulo: ['', [Validators.required, Validators.maxLength(150)]],
      tipo: ['LIBRO', Validators.required],
      subtipo: ['NOVELA'],
      autor: [''],
      anio: [null],
      imagenUrl: [''],
      unidad: ['paginas'],
      totalUnidades: [null, [Validators.min(1)]],
      progresoActual: [0, [Validators.min(0)]],
      estado: ['PENDIENTE'],
      puntuacion: [null, [Validators.min(1), Validators.max(10)]],
      notasGenerales: ['']
    });
  }

  ngOnInit(): void {
    this.cargarDatos();
  }

  get totalObrasResumen(): number {
    return this.estadisticas.reduce((acc, item) => acc + item.totalObras, 0);
  }

  get totalCompletadasResumen(): number {
    return this.estadisticas.reduce((acc, item) => acc + item.completadas, 0);
  }

  cargarDatos(): void {
    this.cargarObras();
    this.cargarEstadisticas();
  }

  cargarObras(): void {
    this.cargando = true;
    this.mensajeError = '';

    this.obraService
      .listar({
        tipo: this.filtroTipo,
        subtipo: this.filtroTipo === 'LIBRO' ? this.filtroSubtipo : '',
        estado: this.filtroEstado,
        busqueda: this.filtroBusqueda
      })
      .subscribe({
        next: (datos) => {
          this.obras = datos;
          this.cargando = false;
        },
        error: () => {
          this.mensajeError = 'No pudimos conectar con el backend (puerto 8080).';
          this.cargando = false;
        }
      });
  }

  cargarEstadisticas(): void {
    this.obraService.obtenerEstadisticas().subscribe({
      next: (datos) => (this.estadisticas = datos),
      error: () => {}
    });
  }

  seleccionarTipo(tipo: TipoObra | ''): void {
    this.filtroTipo = tipo;
    if (tipo !== 'LIBRO') {
      this.filtroSubtipo = '';
    }
    this.cargarObras();
  }

  seleccionarSubtipo(subtipo: string): void {
    this.filtroSubtipo = subtipo;
    this.cargarObras();
  }

  /* ------------------------------------------------------------------ */
  /* Crear obra y buscador externo                                      */
  /* ------------------------------------------------------------------ */

  abrirModalCrear(): void {
    this.modalCrearAbierto = true;
    this.busquedaExterna = '';
    this.resultadosExternos = [];
    this.formNuevaObra.reset({
      titulo: '',
      tipo: this.filtroTipo || 'LIBRO',
      subtipo: this.filtroSubtipo || 'NOVELA',
      autor: '',
      anio: null,
      imagenUrl: '',
      unidad: 'paginas',
      totalUnidades: null,
      progresoActual: 0,
      estado: 'PENDIENTE',
      puntuacion: null,
      notasGenerales: ''
    });
    this.actualizarUnidadPorTipo();
  }

  cerrarModalCrear(): void {
    this.modalCrearAbierto = false;
  }

  actualizarUnidadPorTipo(): void {
    const tipo = this.formNuevaObra.get('tipo')?.value as TipoObra;
    const subtipo = this.formNuevaObra.get('subtipo')?.value as string;

    if (tipo === 'VIDEOJUEGO') {
      this.formNuevaObra.patchValue({ subtipo: null, unidad: 'horas', totalUnidades: null });
    } else if (tipo === 'ANIME' || tipo === 'SERIE') {
      this.formNuevaObra.patchValue({ subtipo: null, unidad: 'episodios' });
    } else if (tipo === 'LIBRO') {
      const sub = subtipo || 'NOVELA';
      const unidad = sub === 'MANGA' || sub === 'COMIC' ? 'capitulos' : 'paginas';
      this.formNuevaObra.patchValue({ subtipo: sub, unidad });
    }
    this.resultadosExternos = [];
  }

  buscarEnWeb(): void {
    if (this.busquedaExterna.trim().length < 2) return;

    const tipo = this.formNuevaObra.get('tipo')?.value as TipoObra;
    const subtipo = this.formNuevaObra.get('subtipo')?.value as string;

    this.buscandoExterno = true;
    this.resultadosExternos = [];

    this.obraService.buscarEnCatalogoExterno(tipo, this.busquedaExterna, subtipo).subscribe({
      next: (lista) => {
        this.resultadosExternos = lista;
        this.buscandoExterno = false;
      },
      error: () => {
        this.buscandoExterno = false;
      }
    });
  }

  aplicarResultadoExterno(item: ResultadoCatalogoExterno): void {
    this.formNuevaObra.patchValue({
      titulo: item.titulo,
      tipo: item.tipo,
      subtipo: item.subtipo,
      autor: item.autor || '',
      anio: item.anio,
      imagenUrl: item.imagenUrl || '',
      unidad: item.unidadSugerida,
      totalUnidades: item.totalSugerido ?? null
    });
    this.resultadosExternos = [];
  }

  guardarNuevaObra(): void {
    if (this.formNuevaObra.invalid) {
      this.formNuevaObra.markAllAsTouched();
      return;
    }

    const v = this.formNuevaObra.value;
    this.obraService
      .crear({
        titulo: v.titulo,
        tipo: v.tipo,
        subtipo: v.tipo === 'LIBRO' ? v.subtipo : null,
        autor: v.autor || null,
        anio: v.anio ? Number(v.anio) : null,
        imagenUrl: v.imagenUrl || null,
        unidad: v.unidad,
        totalUnidades: v.totalUnidades ? Number(v.totalUnidades) : null,
        progresoActual: v.progresoActual ? Number(v.progresoActual) : 0,
        estado: v.estado,
        puntuacion: v.puntuacion ? Number(v.puntuacion) : null,
        notasGenerales: v.notasGenerales || null
      })
      .subscribe({
        next: (creada) => {
          this.cerrarModalCrear();
          this.notificar(`"${creada.titulo}" agregada a tu backlog.`);
          this.cargarDatos();
        },
        error: (err) => {
          this.mensajeError = err.error?.mensaje || 'No se pudo crear la obra.';
        }
      });
  }

  /* ------------------------------------------------------------------ */
  /* Avance rápido (+1), detalle e historial                            */
  /* ------------------------------------------------------------------ */

  sumarUnoRapido(obra: Obra, event: Event): void {
    event.stopPropagation();
    if (obra.totalUnidades !== null && obra.progresoActual >= obra.totalUnidades) return;

    this.obraService.registrarAvance(obra.id, 1, '').subscribe({
      next: (actualizada) => {
        this.reemplazarObraEnLista(actualizada);
        this.cargarEstadisticas();
        this.notificar(`+1 ${actualizada.unidad} en "${actualizada.titulo}".`);
      },
      error: (err) => {
        this.mensajeError = err.error?.mensaje || 'No se pudo registrar el avance.';
      }
    });
  }

  abrirDetalle(obra: Obra): void {
    this.obraSeleccionada = obra;
    this.cantidadAvance = 1;
    this.notaAvance = '';
    this.puntuacionEdicion = obra.puntuacion;
    this.estadoEdicion = obra.estado;
    this.cargarHistorial(obra.id);
  }

  cerrarDetalle(): void {
    this.obraSeleccionada = null;
    this.historialAvances = [];
  }

  cargarHistorial(obraId: number): void {
    this.cargandoAvances = true;
    this.obraService.listarAvances(obraId).subscribe({
      next: (lista) => {
        this.historialAvances = lista;
        this.cargandoAvances = false;
      },
      error: () => {
        this.cargandoAvances = false;
      }
    });
  }

  registrarAvanceDetallado(): void {
    if (!this.obraSeleccionada || this.cantidadAvance < 1) return;

    this.obraService
      .registrarAvance(this.obraSeleccionada.id, this.cantidadAvance, this.notaAvance)
      .subscribe({
        next: (actualizada) => {
          this.obraSeleccionada = actualizada;
          this.estadoEdicion = actualizada.estado;
          this.cantidadAvance = 1;
          this.notaAvance = '';
          this.reemplazarObraEnLista(actualizada);
          this.cargarHistorial(actualizada.id);
          this.cargarEstadisticas();
          this.notificar('Avance registrado.');
        },
        error: (err) => {
          this.mensajeError = err.error?.mensaje || 'No se pudo registrar el avance.';
        }
      });
  }

  guardarEstadoYNota(): void {
    if (!this.obraSeleccionada) return;

    this.obraService
      .actualizar(this.obraSeleccionada.id, {
        estado: this.estadoEdicion,
        puntuacion: this.puntuacionEdicion
      })
      .subscribe({
        next: (actualizada) => {
          this.obraSeleccionada = actualizada;
          this.reemplazarObraEnLista(actualizada);
          this.cargarEstadisticas();
          this.notificar('Cambios guardados.');
        },
        error: (err) => {
          this.mensajeError = err.error?.mensaje || 'No se pudo actualizar la obra.';
        }
      });
  }

  eliminarObraSeleccionada(): void {
    if (!this.obraSeleccionada) return;
    const titulo = this.obraSeleccionada.titulo;
    const id = this.obraSeleccionada.id;

    this.obraService.eliminar(id).subscribe({
      next: () => {
        this.cerrarDetalle();
        this.cargarDatos();
        this.notificar(`"${titulo}" eliminada.`);
      },
      error: () => {
        this.mensajeError = 'No se pudo eliminar la obra.';
      }
    });
  }

  etiquetaTipo(obra: Obra): string {
    if (obra.tipo === 'LIBRO' && obra.subtipo) {
      const mapa: Record<string, string> = {
        NOVELA: 'Novela',
        MANGA: 'Manga',
        COMIC: 'Cómic'
      };
      return mapa[obra.subtipo] || obra.subtipo;
    }
    const nombres: Record<TipoObra, string> = {
      VIDEOJUEGO: 'Videojuego',
      ANIME: 'Anime',
      SERIE: 'Serie',
      LIBRO: 'Libro'
    };
    return nombres[obra.tipo];
  }

  etiquetaEstado(estado: EstadoObra): string {
    const mapa: Record<EstadoObra, string> = {
      PENDIENTE: 'Pendiente',
      EN_PROGRESO: 'En progreso',
      COMPLETADO: 'Completado',
      ABANDONADO: 'Abandonado'
    };
    return mapa[estado];
  }

  private reemplazarObraEnLista(actualizada: Obra): void {
    this.obras = this.obras.map((o) => (o.id === actualizada.id ? actualizada : o));
  }

  private notificar(mensaje: string): void {
    this.mensajeError = '';
    this.mensajeExito = mensaje;
    setTimeout(() => {
      if (this.mensajeExito === mensaje) this.mensajeExito = '';
    }, 3000);
  }
}
