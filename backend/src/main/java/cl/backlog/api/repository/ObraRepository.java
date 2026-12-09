package cl.backlog.api.repository;

import cl.backlog.api.dto.EstadisticaTipoResponse;
import cl.backlog.api.model.EstadoObra;
import cl.backlog.api.model.Obra;
import cl.backlog.api.model.TipoObra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ObraRepository extends JpaRepository<Obra, Long> {

    @Query("""
        SELECT o FROM Obra o
        WHERE (:tipo IS NULL OR o.tipo = :tipo)
          AND (:subtipo = '' OR UPPER(o.subtipo) = :subtipo)
          AND (:estado IS NULL OR o.estado = :estado)
          AND (:patron = '' OR LOWER(o.titulo) LIKE :patron)
        ORDER BY o.actualizadoEn DESC
        """)
    List<Obra> buscarConFiltros(
        @Param("tipo") TipoObra tipo,
        @Param("subtipo") String subtipo,
        @Param("estado") EstadoObra estado,
        @Param("patron") String patron
    );

    @Query("""
        SELECT new cl.backlog.api.dto.EstadisticaTipoResponse(
            o.tipo,
            COUNT(o),
            SUM(CASE WHEN o.estado = cl.backlog.api.model.EstadoObra.COMPLETADO THEN 1L ELSE 0L END),
            AVG(o.puntuacion)
        )
        FROM Obra o
        GROUP BY o.tipo
        """)
    List<EstadisticaTipoResponse> obtenerEstadisticasPorTipo();
}
