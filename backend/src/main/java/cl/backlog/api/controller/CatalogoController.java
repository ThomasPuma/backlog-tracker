package cl.backlog.api.controller;

import cl.backlog.api.dto.ResultadoCatalogoExterno;
import cl.backlog.api.model.TipoObra;
import cl.backlog.api.service.CatalogoExternoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/catalogo")
@CrossOrigin(origins = "http://localhost:4200")
public class CatalogoController {

    private final CatalogoExternoService catalogoExternoService;

    public CatalogoController(CatalogoExternoService catalogoExternoService) {
        this.catalogoExternoService = catalogoExternoService;
    }

    @GetMapping("/buscar")
    public List<ResultadoCatalogoExterno> buscar(
        @RequestParam TipoObra tipo,
        @RequestParam(required = false) String subtipo,
        @RequestParam String q
    ) {
        return catalogoExternoService.buscar(tipo, subtipo, q);
    }
}
