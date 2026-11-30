package cl.duoc.psicoevalua.evaluation.api;

import cl.duoc.psicoevalua.evaluation.api.dto.TraceEventRequest;
import cl.duoc.psicoevalua.evaluation.api.dto.TraceEventResponse;
import cl.duoc.psicoevalua.evaluation.service.TraceabilityService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assignments/audit")
public class TraceabilityController {
    private final TraceabilityService service;

    public TraceabilityController(TraceabilityService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Consultar trazabilidad y archivo histórico")
    public List<TraceEventResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un evento de trazabilidad")
    public TraceEventResponse record(
            @Valid @RequestBody TraceEventRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.record(request, jwt);
    }
}
