package cl.backlog.api.service;

import cl.backlog.api.dto.*;
import cl.backlog.api.exception.RecursoNoEncontradoException;
import cl.backlog.api.exception.ReglaNegocioException;
import cl.backlog.api.model.EstadoObra;
import cl.backlog.api.model.Obra;
import cl.backlog.api.model.RegistroAvance;
import cl.backlog.api.model.TipoObra;
import cl.backlog.api.repository.ObraRepository;
import cl.backlog.api.repository.RegistroAvanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class ObraService {

    private static final Set<String> UNIDADES_VALIDAS = Set.of("horas", "episodios", "paginas", "capitulos");

    private final ObraRepository obraRepository;
    private final RegistroAvanceRepository registroAvanceRepository;

    // Inyección de dependencias por constructor (buena práctica recomendada en Spring)
    public ObraService(
        ObraRepository obraRepository,
        RegistroAvanceRepository registroAvanceRepository
    ) {
        this.obraRepository = obraRepository;
        this.registroAvanceRepository = registroAvanceRepository;
    }

    @Transactional(readOnly = true)
    public List<ObraResponse> listar(TipoObra tipo, String subtipo, EstadoObra estado, String busqueda) {
        String filtroSubtipo = (subtipo == null || subtipo.isBlank()) ? "" : subtipo.trim().toUpperCase();
        String patron = (busqueda == null || busqueda.isBlank())
            ? ""
            : "%" + busqueda.trim().toLowerCase() + "%";

        return obraRepository.buscarConFiltros(tipo, filtroSubtipo, estado, patron).stream()
            .map(ObraResponse::desde)
            .toList();
    }

    @Transactional(readOnly = true)
    public ObraResponse obtenerPorId(Long id) {
        Obra obra = buscarObraOError(id);
        return ObraResponse.desde(obra);
    }

    @Transactional
    public ObraResponse crear(CrearObraRequest request) {
        String subtipo = normalizarSubtipo(request.tipo(), request.subtipo());
        String unidad = resolverUnidad(request.tipo(), subtipo, request.unidad());

        Obra obra = new Obra();
        obra.setTitulo(request.titulo().trim());
        obra.setTipo(request.tipo());
        obra.setSubtipo(subtipo);
        obra.setAutor(limpiarTextoOpcional(request.autor()));
        obra.setAnio(request.anio());
        obra.setImagenUrl(limpiarTextoOpcional(request.imagenUrl()));
        obra.setUnidad(unidad);
        obra.setTotalUnidades(request.totalUnidades());
        int progresoInicial = request.progresoActual() != null ? request.progresoActual() : 0;
        if (request.totalUnidades() != null && progresoInicial > request.totalUnidades()) {
            throw new ReglaNegocioException(
                "El progreso inicial no puede superar el total (" + request.totalUnidades() + " " + unidad + ")."
            );
        }

        EstadoObra estadoInicial = request.estado() != null ? request.estado() : EstadoObra.PENDIENTE;
        if (estadoInicial == EstadoObra.COMPLETADO && request.totalUnidades() != null) {
            progresoInicial = request.totalUnidades();
        } else if (progresoInicial > 0 && estadoInicial == EstadoObra.PENDIENTE) {
            estadoInicial = (request.totalUnidades() != null && progresoInicial == request.totalUnidades())
                ? EstadoObra.COMPLETADO
                : EstadoObra.EN_PROGRESO;
        }

        obra.setProgresoActual(progresoInicial);
        obra.setEstado(estadoInicial);
        obra.setPuntuacion(request.puntuacion());
        obra.setNotasGenerales(limpiarTextoOpcional(request.notasGenerales()));

        Obra guardada = obraRepository.save(obra);
        return ObraResponse.desde(guardada);
    }

    @Transactional
    public ObraResponse actualizar(Long id, ActualizarObraRequest request) {
        Obra obra = buscarObraOError(id);

        if (request.estado() != null) {
            obra.setEstado(request.estado());
            if (request.estado() == EstadoObra.COMPLETADO && obra.getTotalUnidades() != null) {
                obra.setProgresoActual(obra.getTotalUnidades());
            }
        }

        if (request.puntuacion() != null) {
            obra.setPuntuacion(request.puntuacion());
        }

        if (request.notasGenerales() != null) {
            obra.setNotasGenerales(limpiarTextoOpcional(request.notasGenerales()));
        }

        Obra actualizada = obraRepository.save(obra);
        return ObraResponse.desde(actualizada);
    }

    @Transactional
    public ObraResponse registrarAvance(Long id, RegistrarAvanceRequest request) {
        Obra obra = buscarObraOError(id);

        int nuevoProgreso = obra.getProgresoActual() + request.cantidadAvanzada();

        if (obra.getTotalUnidades() != null && nuevoProgreso > obra.getTotalUnidades()) {
            throw new ReglaNegocioException(
                "El avance supera el total (" + obra.getTotalUnidades() + " " + obra.getUnidad() + ")."
            );
        }

        obra.setProgresoActual(nuevoProgreso);

        if (obra.getTotalUnidades() != null && nuevoProgreso == obra.getTotalUnidades()) {
            obra.setEstado(EstadoObra.COMPLETADO);
        } else if (obra.getEstado() != EstadoObra.COMPLETADO) {
            obra.setEstado(EstadoObra.EN_PROGRESO);
        }

        RegistroAvance registro = new RegistroAvance();
        registro.setObra(obra);
        registro.setCantidadAvanzada(request.cantidadAvanzada());
        registro.setNota(limpiarTextoOpcional(request.nota()));

        // Ambas escrituras corren dentro de la misma transacción (@Transactional):
        // si una falla, PostgreSQL hace ROLLBACK de todo automáticamente.
        registroAvanceRepository.save(registro);
        Obra actualizada = obraRepository.save(obra);

        return ObraResponse.desde(actualizada);
    }

    @Transactional(readOnly = true)
    public List<AvanceResponse> listarAvances(Long id) {
        buscarObraOError(id);
        return registroAvanceRepository.findByObraIdOrderByRegistradoEnDesc(id).stream()
            .map(AvanceResponse::desde)
            .toList();
    }

    @Transactional
    public void eliminar(Long id) {
        Obra obra = buscarObraOError(id);
        obraRepository.delete(obra);
    }

    @Transactional(readOnly = true)
    public List<EstadisticaTipoResponse> obtenerEstadisticas() {
        return obraRepository.obtenerEstadisticasPorTipo();
    }

    private String normalizarSubtipo(TipoObra tipo, String subtipo) {
        String limpio = limpiarTextoOpcional(subtipo);
        if (limpio != null) {
            return limpio.toUpperCase();
        }
        return tipo == TipoObra.LIBRO ? "NOVELA" : null;
    }

    private String resolverUnidad(TipoObra tipo, String subtipo, String unidadSolicitada) {
        if (unidadSolicitada != null && !unidadSolicitada.isBlank()) {
            String normalizada = unidadSolicitada.trim().toLowerCase();
            if (!UNIDADES_VALIDAS.contains(normalizada)) {
                throw new ReglaNegocioException("Unidad no válida: " + unidadSolicitada);
            }
            return normalizada;
        }
        if (tipo == TipoObra.LIBRO && ("MANGA".equals(subtipo) || "COMIC".equals(subtipo))) {
            return "capitulos";
        }
        return tipo.getUnidadPorDefecto();
    }

    private Obra buscarObraOError(Long id) {
        return obraRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("No existe una obra con id " + id));
    }

    private String limpiarTextoOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}
