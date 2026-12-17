package com.ducvm.backend.util;

import com.ducvm.backend.dto.response.ApiErrorResponse;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.exception.ApiException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleBindingErrors(
        BindException exception,
        HttpServletRequest request
    ) {
        Map<String, String> details = new TreeMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
            details.merge(error.getField(), defaultMessage(error.getDefaultMessage()),
                (first, next) -> first + "; " + next));
        exception.getBindingResult().getGlobalErrors().forEach(error ->
            details.merge(error.getObjectName(), defaultMessage(error.getDefaultMessage()),
                (first, next) -> first + "; " + next));

        return errorResponse(
            HttpStatus.BAD_REQUEST,
            "Request validation failed",
            details,
            request
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleConstraintViolations(
        ConstraintViolationException exception,
        HttpServletRequest request
    ) {
        boolean responseViolation = exception.getConstraintViolations().stream()
            .map(ConstraintViolation::getPropertyPath)
            .map(Object::toString)
            .anyMatch(path -> path.contains("<return value>"));

        if (responseViolation) {
            log.error("Response validation failed for {} {}",
                request.getMethod(), request.getRequestURI(), exception);
            return errorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "The server could not produce a valid response",
                Map.of(),
                request
            );
        }

        Map<String, String> details = exception.getConstraintViolations().stream()
            .collect(Collectors.toMap(
                violation -> violation.getPropertyPath().toString(),
                ConstraintViolation::getMessage,
                (first, next) -> first + "; " + next,
                TreeMap::new
            ));

        return errorResponse(
            HttpStatus.BAD_REQUEST,
            "Request validation failed",
            details,
            request
        );
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleApiException(
        ApiException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            exception.getStatusCode(),
            exception.getMessage(),
            exception.getDetails(),
            request
        );
    }

    @ExceptionHandler({
        MissingServletRequestParameterException.class,
        MissingRequestHeaderException.class,
        MissingServletRequestPartException.class,
        MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleInvalidRequestParameters(
        Exception exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.BAD_REQUEST,
            "Request parameter is missing or invalid",
            Map.of("request", defaultMessage(exception.getMessage())),
            request
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleUnreadableRequest(
        HttpMessageNotReadableException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.BAD_REQUEST,
            "Request body is missing or malformed",
            Map.of(),
            request
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleMethodNotAllowed(
        HttpRequestMethodNotSupportedException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.METHOD_NOT_ALLOWED,
            "HTTP method is not supported for this endpoint",
            Map.of("method", defaultMessage(exception.getMethod())),
            request
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleUnsupportedMediaType(
        HttpMediaTypeNotSupportedException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
            "Content type is not supported for this endpoint",
            Map.of("contentType", defaultMessage(exception.getContentType() == null
                ? null
                : exception.getContentType().toString())),
            request
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleUploadTooLarge(
        MaxUploadSizeExceededException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.PAYLOAD_TOO_LARGE,
            "Uploaded file exceeds the allowed size",
            Map.of(),
            request
        );
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleNotAcceptable(
        HttpMediaTypeNotAcceptableException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.NOT_ACCEPTABLE,
            "Requested response format is not supported",
            Map.of(),
            request
        );
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleNotFound(
        Exception exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.NOT_FOUND,
            "Endpoint or resource was not found",
            Map.of(),
            request
        );
    }

    @ExceptionHandler({EntityNotFoundException.class, java.util.NoSuchElementException.class})
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleMissingEntity(
        Exception exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.NOT_FOUND,
            "Requested resource was not found",
            Map.of(),
            request
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleDataConflict(
        DataIntegrityViolationException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.CONFLICT,
            "The request conflicts with existing data or a data rule",
            Map.of(),
            request
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleAccessDenied(
        AccessDeniedException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.FORBIDDEN,
            "You are not allowed to perform this action",
            Map.of(),
            request
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleAuthenticationFailure(
        AuthenticationException exception,
        HttpServletRequest request
    ) {
        return errorResponse(
            HttpStatus.UNAUTHORIZED,
            "Authentication failed",
            Map.of(),
            request
        );
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleMethodValidation(
        HandlerMethodValidationException exception,
        HttpServletRequest request
    ) {
        if (exception.isForReturnValue()) {
            log.error("Controller response validation failed for {} {}",
                request.getMethod(), request.getRequestURI(), exception);
            return errorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "The server could not produce a valid response",
                Map.of(),
                request
            );
        }

        return errorResponse(
            HttpStatus.BAD_REQUEST,
            "Request validation failed",
            Map.of(),
            request
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleResponseStatus(
        ResponseStatusException exception,
        HttpServletRequest request
    ) {
        String message = exception.getReason() == null
            ? exception.getStatusCode().toString()
            : exception.getReason();
        return errorResponse(exception.getStatusCode(), message, Map.of(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<ApiErrorResponse>> handleUnexpectedException(
        Exception exception,
        HttpServletRequest request
    ) {
        log.error("Unhandled request failure for {} {}", request.getMethod(), request.getRequestURI(), exception);
        return errorResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred",
            Map.of(),
            request
        );
    }

    private ResponseEntity<ApiResponse<ApiErrorResponse>> errorResponse(
        HttpStatusCode status,
        String message,
        Map<String, String> details,
        HttpServletRequest request
    ) {
        ApiErrorResponse error = new ApiErrorResponse(
            defaultMessage(message),
            details == null ? Map.of() : details,
            request.getRequestURI(),
            OffsetDateTime.now()
        );

        return ResponseEntity.status(status)
            .body(ApiResponse.of(status.value(), error));
    }

    private static String defaultMessage(String message) {
        return message == null || message.isBlank() ? "Invalid value" : message;
    }
}
