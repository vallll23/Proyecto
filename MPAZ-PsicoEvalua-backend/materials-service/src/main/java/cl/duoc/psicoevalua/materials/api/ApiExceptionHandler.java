package cl.duoc.psicoevalua.materials.api;

import cl.duoc.psicoevalua.materials.service.InstrumentNotFoundException;
import cl.duoc.psicoevalua.materials.service.InvalidInstrumentException;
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

    @ExceptionHandler(InstrumentNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError notFound(InstrumentNotFoundException exception) {
        return new ApiError(Instant.now(), 404, "INSTRUMENT_NOT_FOUND", exception.getMessage(), Map.of());
    }

    @ExceptionHandler(InvalidInstrumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalid(InvalidInstrumentException exception) {
        return new ApiError(Instant.now(), 400, "INVALID_INSTRUMENT", exception.getMessage(), Map.of());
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
