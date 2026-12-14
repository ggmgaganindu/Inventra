package com.inventra.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/inventory/categories")
class CategoryController {
    private final Categories categories;
    CategoryController(Categories categories) { this.categories = categories; }

    record Input(@NotBlank @Size(max=80) String name, @Size(max=255) String description) {}

    @GetMapping
    List<Category> list() { return categories.findAll(); }

    @GetMapping("/{id}")
    Category get(@PathVariable Long id) {
        return categories.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @PostMapping @ResponseStatus(CREATED)
    Category create(@Valid @RequestBody Input input) {
        Category category = new Category();
        category.name = input.name().strip();
        category.description = input.description();
        return categories.save(category);
    }

    @PutMapping("/{id}")
    Category update(@PathVariable Long id, @Valid @RequestBody Input input) {
        Category category = get(id);
        category.name = input.name().strip();
        category.description = input.description();
        return categories.save(category);
    }

    @DeleteMapping("/{id}") @ResponseStatus(NO_CONTENT)
    void delete(@PathVariable Long id) { categories.delete(get(id)); }
}
