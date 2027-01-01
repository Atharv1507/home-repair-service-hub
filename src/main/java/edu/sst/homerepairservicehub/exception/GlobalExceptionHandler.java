package edu.sst.homerepairservicehub.exception;

import edu.sst.homerepairservicehub.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.databind.DatabindException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(CustomerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCustomerProfileNotFound(
            CustomerProfileNotFoundException exception, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(404, exception.getMessage(), request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(404).body(error);
    }

    @ExceptionHandler(RepairRequestNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRepairRequestNotFound(
            RepairRequestNotFoundException exception, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(404, exception.getMessage(), request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(404).body(error);
    }

    @ExceptionHandler(DuplicateCustomerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateCustomerProfileEmail(
            DuplicateCustomerProfileEmailException exception, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(409, exception.getMessage(), request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(409).body(error);
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException exception, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(400, exception.getMessage(), request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(400).body(error);
    }

    // @Valid failed on a request body
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        ErrorResponse error = new ErrorResponse(400, "Validation failed", request.getRequestURI(), errors);
        return ResponseEntity.status(400).body(error);
    }

    // A path variable or query parameter broke its rule
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            ConstraintViolationException exception, HttpServletRequest request) {
        Map<String, String> errors = new HashMap<>();
        for (ConstraintViolation<?> violation : exception.getConstraintViolations()) {
            // The path looks like "findById.id", so keep only the part after the dot
            String path = violation.getPropertyPath().toString();
            errors.put(path.substring(path.indexOf('.') + 1), violation.getMessage());
        }
        ErrorResponse error = new ErrorResponse(400, "Validation failed", request.getRequestURI(), errors);
        return ResponseEntity.status(400).body(error);
    }

    // Unreadable body, wrong parameter type or missing required parameter
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception exception, HttpServletRequest request) {
        Map<String, String> errors = new HashMap<>();
        if (exception instanceof MethodArgumentTypeMismatchException mismatch) {
            errors.put(mismatch.getName(), "has the wrong type");
        } else if (exception instanceof MissingServletRequestParameterException missing) {
            errors.put(missing.getParameterName(), "is required");
        } else if (exception.getCause() instanceof DatabindException jsonError && !jsonError.getPath().isEmpty()) {
            // The JSON was readable but one field was null or had the wrong type
            errors.put(jsonError.getPath().get(0).getPropertyName(), "must not be null or have the wrong type");
        }
        ErrorResponse error = new ErrorResponse(400, "Malformed request", request.getRequestURI(), errors);
        return ResponseEntity.status(400).body(error);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(405, "HTTP method not supported", request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(405).headers(exception.getHeaders()).body(error);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(415, "Content type not supported", request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(415).headers(exception.getHeaders()).body(error);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotAcceptable(
            HttpMediaTypeNotAcceptableException exception, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(406, "Only JSON responses are available", request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(406).contentType(MediaType.APPLICATION_JSON).body(error);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException exception, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(404, "Path not found", request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(404).body(error);
    }

    // Anything unexpected: log the real cause, return a safe message
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception exception, HttpServletRequest request) {
        logger.error("Unexpected error", exception);
        ErrorResponse error = new ErrorResponse(500, "Internal server error", request.getRequestURI(), new HashMap<>());
        return ResponseEntity.status(500).body(error);
    }
}
