package com.coworkhub.presentation.error;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.InvalidRequestException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.security.SecurityErrorHandler;

/**
 * Traduce todas las excepciones a una respuesta HTTP con el cuerpo único
 * {"error", "codigo", "timestamp"}. Ninguna regla de negocio responde 500.
 * <p>
 * Extiende ResponseEntityExceptionHandler para que los errores propios de Spring MVC
 * (JSON mal formado, parámetro faltante, método no permitido...) conserven su código HTTP
 * pero usen el mismo cuerpo.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ErrorResponseFactory errors;

    public GlobalExceptionHandler(ErrorResponseFactory errors) {
        this.errors = errors;
    }

    /** 409: se violó una regla de negocio; el código es la regla (RN-01, RN-08...). */
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ErrorResponse> handleBusinessRule(BusinessRuleException ex) {
        return respond(HttpStatus.CONFLICT, ex.getMessage(), ex.getRule().code());
    }

    /** 404: el recurso no existe. */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), ErrorCode.NOT_FOUND);
    }

    /** 400: datos faltantes o incoherentes detectados en el negocio. */
    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(InvalidRequestException ex) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), ErrorCode.INVALID_REQUEST);
    }

    /**
     * 409: la base de datos rechazó un valor único repetido. Pasa si dos solicitudes
     * simultáneas crean el mismo nombre, documento o usuario y ambas superan la validación previa (RN-11).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Violación de integridad: {}", ex.getMostSpecificCause().getMessage());
        return respond(HttpStatus.CONFLICT, "Ya existe un registro con esos datos únicos", "RN-11");
    }

    /** 409: no se pudo obtener el bloqueo porque otra operación modifica el mismo recurso. */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleLockFailure(PessimisticLockingFailureException ex) {
        log.warn("Bloqueo no disponible: {}", ex.getMessage());
        return respond(HttpStatus.CONFLICT,
                "Otra operación está modificando el mismo recurso; intente de nuevo", ErrorCode.CONCURRENCY);
    }

    /**
     * 403: {@code @PreAuthorize} rechazó la operación (rol sin permiso o datos de otro miembro).
     * Sin este handler, el handler genérico respondería 500.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return respond(HttpStatus.FORBIDDEN, SecurityErrorHandler.FORBIDDEN_MESSAGE, ErrorCode.FORBIDDEN);
    }

    /** 401: usuario o contraseña incorrectos en POST /auth/login, o la autenticación falló en un controlador. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        String message = ex instanceof BadCredentialsException
                ? SecurityErrorHandler.BAD_CREDENTIALS_MESSAGE
                : SecurityErrorHandler.UNAUTHORIZED_MESSAGE;
        return respond(HttpStatus.UNAUTHORIZED, message, ErrorCode.UNAUTHORIZED);
    }

    /** 500: cualquier error inesperado. Se registra completo, pero no se exponen detalles internos. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Error inesperado", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado", ErrorCode.INTERNAL);
    }

    /** Errores propios de Spring MVC: conserva su código HTTP y usa el cuerpo único. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        ErrorResponse error = errors.create(messageFor(ex), codeFor(ex, statusCode));
        return ResponseEntity.status(statusCode).headers(headers).body(error);
    }

    private static String messageFor(Exception ex) {
        return switch (ex) {
            case MethodArgumentNotValidException e -> e.getBindingResult().getAllErrors().stream()
                    .map(error -> error.getDefaultMessage())
                    .sorted()
                    .collect(Collectors.joining("; "));
            case HandlerMethodValidationException e -> e.getAllErrors().stream()
                    .map(error -> error.getDefaultMessage())
                    .sorted()
                    .collect(Collectors.joining("; "));
            case MissingServletRequestParameterException e -> "Falta el parámetro obligatorio '" + e.getParameterName() + "'";
            case TypeMismatchException e -> "El valor '" + e.getValue() + "' no es válido para '" + e.getPropertyName() + "'";
            case HttpMessageNotReadableException e -> "El cuerpo de la solicitud no es un JSON válido o tiene un valor con formato incorrecto";
            case HttpRequestMethodNotSupportedException e -> "El método " + e.getMethod() + " no está permitido en esta ruta";
            case HttpMediaTypeNotSupportedException e -> "El tipo de contenido no es compatible; use application/json";
            case NoResourceFoundException e -> "La ruta /" + e.getResourcePath() + " no existe";
            default -> ex.getMessage();
        };
    }

    private static String codeFor(Exception ex, HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> ex instanceof MethodArgumentNotValidException || ex instanceof HandlerMethodValidationException
                    ? ErrorCode.VALIDATION : ErrorCode.INVALID_REQUEST;
            case 404 -> ErrorCode.NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            case 415 -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> "HTTP_" + status.value();
        };
    }

    private ResponseEntity<ErrorResponse> respond(HttpStatus status, String message, String code) {
        return ResponseEntity.status(status).body(errors.create(message, code));
    }
}
