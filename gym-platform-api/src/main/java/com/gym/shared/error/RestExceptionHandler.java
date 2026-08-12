package com.gym.shared.error;

import com.gym.shared.api.ApiResponse;
import com.gym.shared.persistence.SqlErrors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestControllerAdvice
public class RestExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(RestExceptionHandler.class);

    private final List<DataIntegrityViolationMessageResolver> integrityMessageResolvers;

    public RestExceptionHandler(
            List<DataIntegrityViolationMessageResolver> integrityMessageResolvers
    ) {
        this.integrityMessageResolvers = List.copyOf(integrityMessageResolvers);
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiResponse<Void>> handleDomain(DomainException ex) {
        return respond(ex.errorCode(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return respond(ErrorCode.VALIDATION_ERROR, message);
    }


    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return respond(ErrorCode.INVALID_PARAMETER, "Invalid value for parameter '" + ex.getName() + "'");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
        return respond(ErrorCode.NOT_FOUND, "Resource not found");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
        Optional<String> integrityMessage = resolveIntegrityMessage(ex);
        if (integrityMessage.isPresent()) {
            return respond(ErrorCode.CONFLICT, integrityMessage.get());
        }
        return respond(ErrorCode.INTERNAL_ERROR, "An unexpected error occurred");
    }

    private ResponseEntity<ApiResponse<Void>> respond(ErrorCode code, String message) {
        return ResponseEntity
                .status(code.httpStatus())
                .body(ApiResponse.error(code.code(), message));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataConflict(DataIntegrityViolationException ex) {
        Optional<String> integrityMessage = resolveIntegrityMessage(ex);
        if (integrityMessage.isPresent()) {
            return respond(ErrorCode.CONFLICT, integrityMessage.get());
        }
        if (SqlErrors.isUniqueViolation(ex)) {
            return respond(ErrorCode.CONFLICT, "Resource already exists or violates a unique constraint");
        }
        return respond(ErrorCode.CONFLICT, "Data integrity violation");
    }

    private Optional<String> resolveIntegrityMessage(Throwable exception) {
        for (DataIntegrityViolationMessageResolver resolver : integrityMessageResolvers) {
            try {
                Optional<String> message = resolver.resolve(exception);
                if (message.isPresent()) {
                    return message;
                }
            } catch (RuntimeException resolverFailure) {
                LOGGER.warn(
                        "Failed to resolve a data-integrity violation with {}",
                        resolver.getClass().getName(),
                        resolverFailure
                );
            }
        }
        return Optional.empty();
    }

}
