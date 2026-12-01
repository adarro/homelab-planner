package dev.homelab.web;

import dev.homelab.application.EntityNotFoundException;
import dev.homelab.application.MigrationPlanNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(EntityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError notFound(EntityNotFoundException exception) {
        return new ApiError(exception.getMessage());
    }

    @ExceptionHandler(MigrationPlanNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError migrationPlanNotFound(MigrationPlanNotFoundException exception) {
        return new ApiError(exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError badRequest(IllegalArgumentException exception) {
        return new ApiError(exception.getMessage());
    }

    @ExceptionHandler(DiscoveryUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiError discoveryUnavailable(DiscoveryUnavailableException exception) {
        return new ApiError(exception.getMessage());
    }
}
