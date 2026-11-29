package cl.duoc.psicoevalua.evaluation.api;

import cl.duoc.psicoevalua.evaluation.api.dto.AssignmentResponse;
import cl.duoc.psicoevalua.evaluation.api.dto.AuditEventResponse;
import cl.duoc.psicoevalua.evaluation.api.dto.CreateAssignmentRequest;
import cl.duoc.psicoevalua.evaluation.api.dto.ObservationRequest;
import cl.duoc.psicoevalua.evaluation.api.dto.RedeemCodeRequest;
import cl.duoc.psicoevalua.evaluation.api.dto.SubmitResponsesRequest;
import cl.duoc.psicoevalua.evaluation.service.EvaluationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assignments")
@Tag(name = "Evaluaciones", description = "Asignaciones, códigos, respuestas y revisión")
public class AssignmentController {
    private final EvaluationService service;

    public AssignmentController(EvaluationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Asignar una evaluación")
    public AssignmentResponse create(@Valid @RequestBody CreateAssignmentRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.create(request, jwt);
    }

    @GetMapping
    @Operation(summary = "Listar asignaciones visibles para el rol autenticado")
    public List<AssignmentResponse> list(@AuthenticationPrincipal Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        if ("PSYCHOLOGIST".equals(role)) return service.listForPsychologist(jwt);
        if ("STUDENT".equals(role)) return service.listForStudent(jwt);
        return List.of();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar una asignación")
    public AssignmentResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        return "PSYCHOLOGIST".equals(role)
                ? service.getForPsychologist(id, jwt)
                : service.getForStudent(id, jwt);
    }

    @PostMapping("/redeem")
    @Operation(summary = "Canjear un código")
    public AssignmentResponse redeem(@Valid @RequestBody RedeemCodeRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.redeem(request.code(), jwt);
    }

    @PostMapping("/{id}/responses")
    @Operation(summary = "Enviar respuestas")
    public AssignmentResponse submit(@PathVariable Long id,
                                     @Valid @RequestBody SubmitResponsesRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.submit(id, request.responses(), jwt);
    }

    @PostMapping("/{id}/observation")
    @Operation(summary = "Guardar observación y opcionalmente marcar revisada")
    public AssignmentResponse observe(@PathVariable Long id,
                                      @Valid @RequestBody ObservationRequest request,
                                      @AuthenticationPrincipal Jwt jwt) {
        return service.observe(id, request.observation(), request.markReviewed(), jwt);
    }

    @GetMapping("/audit")
    @Operation(summary = "Consultar trazabilidad de las asignaciones del psicólogo")
    public List<AuditEventResponse> audit(@AuthenticationPrincipal Jwt jwt) {
        if (!"PSYCHOLOGIST".equals(jwt.getClaimAsString("role"))) {
            return List.of();
        }
        return service.auditHistory(jwt);
    }
}
