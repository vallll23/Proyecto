package cl.duoc.psicoevalua.materials.api;

import cl.duoc.psicoevalua.materials.api.dto.InstrumentRequest;
import cl.duoc.psicoevalua.materials.api.dto.InstrumentResponse;
import cl.duoc.psicoevalua.materials.service.InstrumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/materials")
@Tag(name = "Materiales", description = "Instrumentos y cuestionarios")
public class InstrumentController {
    private final InstrumentService service;

    public InstrumentController(InstrumentService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar instrumentos")
    public List<InstrumentResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un instrumento")
    public InstrumentResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear instrumento")
    public InstrumentResponse create(@Valid @RequestBody InstrumentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modificar instrumento")
    public InstrumentResponse update(@PathVariable Long id,
                                     @Valid @RequestBody InstrumentRequest request) {
        return service.update(id, request);
    }
}
