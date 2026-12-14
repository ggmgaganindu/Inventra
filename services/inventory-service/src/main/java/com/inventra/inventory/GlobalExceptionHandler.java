package com.inventra.inventory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import static org.springframework.http.HttpStatus.*;

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(InsufficientStockException.class)
    @ResponseStatus(BAD_REQUEST)
    Map<String,String> insufficient() {
        return Map.of("error", "Insufficient stock");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(CONFLICT)
    Map<String,String> conflict() {
        return Map.of("error", "Duplicate value or record still in use");
    }
}
