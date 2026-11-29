package cl.duoc.psicoevalua.evaluation.api;

import cl.duoc.psicoevalua.evaluation.service.EvaluationExceptions;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    record ApiError(Instant timestamp, int status, String code, String message, Map<String, String> fields) {}

    @ExceptionHandler(EvaluationExceptions.AssignmentNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError notFound(EvaluationExceptions.AssignmentNotFoundException exception) {
        return new ApiError(Instant.now(), 404, "ASSIGNMENT_NOT_FOUND", exception.getMessage(), Map.of());
    }

    @ExceptionHandler(EvaluationExceptions.CodeNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError codeNotFound(EvaluationExceptions.CodeNotFoundException exception) {
        return new ApiError(Instant.now(), 404, "CODE_NOT_FOUND", exception.getMessage(), Map.of());
    }

    @ExceptionHandler(EvaluationExceptions.StudentNotFoundException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError studentNotFound(EvaluationExceptions.StudentNotFoundException exception) {
        return new ApiError(Instant.now(), 400, "STUDENT_NOT_FOUND", exception.getMessage(), Map.of());
    }

    @ExceptionHandler(EvaluationExceptions.AssignmentOwnershipException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiError ownership(EvaluationExceptions.AssignmentOwnershipException exception) {
        return new ApiError(Instant.now(), 403, "ASSIGNMENT_OWNER_MISMATCH", exception.getMessage(), Map.of());
    }

    @ExceptionHandler({EvaluationExceptions.InvalidAssignmentStateException.class,
            EvaluationExceptions.InvalidInstrumentException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalid(RuntimeException exception) {
        String code = exception instanceof EvaluationExceptions.InvalidInstrumentException
                ? "INVALID_INSTRUMENT" : "INVALID_ASSIGNMENT";
        return new ApiError(Instant.now(), 400, code, exception.getMessage(), Map.of());
    }

    @ExceptionHandler({EvaluationExceptions.InstrumentServiceException.class,
            EvaluationExceptions.IdentityServiceException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiError dependencyUnavailable(RuntimeException exception) {
        String code = exception instanceof EvaluationExceptions.IdentityServiceException
                ? "IDENTITY_SERVICE_UNAVAILABLE" : "INSTRUMENT_SERVICE_UNAVAILABLE";
        return new ApiError(Instant.now(), 503, code, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError validation(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return new ApiError(Instant.now(), 400, "VALIDATION_FAILED", "Revisa los datos enviados.", fields);
    }
}
