package com.ob22a.ai_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AiCustomerNotFoundException.class)
    public ProblemDetail handleCustomerNotFound(AiCustomerNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Customer Not Found", ex.getMessage());
    }

    @ExceptionHandler(AiProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(AiProductNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Product Not Found", ex.getMessage());
    }

    @ExceptionHandler(UnsupportedQuestionException.class)
    public ProblemDetail handleUnsupported(UnsupportedQuestionException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Unsupported Question", ex.getMessage());
    }

    @ExceptionHandler(OllamaUnavailableException.class)
    public ProblemDetail handleOllama(OllamaUnavailableException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Ollama Unavailable", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "Validation Failed", "Invalid request body");
        detail.setProperty("errors", errors);
        return detail;
    }

    private ProblemDetail problem(HttpStatus status, String title, String detailText) {
        ProblemDetail detail = ProblemDetail.forStatus(status);
        detail.setTitle(title);
        detail.setDetail(detailText);
        return detail;
    }
}
