package cl.backlog.api.controller;

import cl.backlog.api.dto.*;
import cl.backlog.api.model.EstadoObra;
import cl.backlog.api.model.TipoObra;
import cl.backlog.api.service.ObraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/obras")
@CrossOrigin(origins = "http://localhost:4200")
public class ObraController {

    private final ObraService obraService;

    public ObraController(ObraService obraService) {
        this.obraService = obraService;
    }

    @GetMapping
    public List<ObraResponse> listar(
        @RequestParam(required = false) TipoObra tipo,
        @RequestParam(required = false) String subtipo,
        @RequestParam(required = false) EstadoObra estado,
        @RequestParam(required = false) String busqueda
    ) {
        return obraService.listar(tipo, subtipo, estado, busqueda);
    }

    @GetMapping("/estadisticas")
    public List<EstadisticaTipoResponse> obtenerEstadisticas() {
        return obraService.obtenerEstadisticas();
    }

    @GetMapping("/{id}")
    public ObraResponse obtenerPorId(@PathVariable Long id) {
        return obraService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<ObraResponse> crear(@Valid @RequestBody CrearObraRequest request) {
        ObraResponse creada = obraService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PatchMapping("/{id}")
    public ObraResponse actualizar(
        @PathVariable Long id,
        @Valid @RequestBody ActualizarObraRequest request
    ) {
        return obraService.actualizar(id, request);
    }

    @PostMapping("/{id}/avances")
    public ObraResponse registrarAvance(
        @PathVariable Long id,
        @Valid @RequestBody RegistrarAvanceRequest request
    ) {
        return obraService.registrarAvance(id, request);
    }

    @GetMapping("/{id}/avances")
    public List<AvanceResponse> listarAvances(@PathVariable Long id) {
        return obraService.listarAvances(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        obraService.eliminar(id);
    }
}
