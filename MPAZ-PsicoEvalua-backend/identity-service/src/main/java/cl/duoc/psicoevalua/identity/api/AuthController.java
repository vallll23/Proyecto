package cl.duoc.psicoevalua.identity.api;

import cl.duoc.psicoevalua.identity.api.dto.AuthResponse;
import cl.duoc.psicoevalua.identity.api.dto.LoginRequest;
import cl.duoc.psicoevalua.identity.api.dto.ProfileResponse;
import cl.duoc.psicoevalua.identity.api.dto.RegisterStudentRequest;
import cl.duoc.psicoevalua.identity.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Identidad", description = "Registro e inicio de sesión de PsicoEvalua")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/students")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una cuenta de estudiante")
    public ProfileResponse registerStudent(@Valid @RequestBody RegisterStudentRequest request) {
        return authService.registerStudent(request);
    }

    @PostMapping("/auth/login")
    @Operation(summary = "Iniciar sesión y obtener JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/users/me")
    @Operation(summary = "Consultar el perfil asociado al token")
    public ProfileResponse profile(@AuthenticationPrincipal Jwt jwt) {
        return authService.profile(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/users/students")
    @Operation(summary = "Listar cuentas de estudiante para asignaciones")
    public java.util.List<ProfileResponse> students() {
        return authService.students();
    }

    @GetMapping("/users/students/{id}")
    @Operation(summary = "Consultar un estudiante por su identificador")
    public ProfileResponse student(@org.springframework.web.bind.annotation.PathVariable long id) {
        return authService.student(id);
    }
}
