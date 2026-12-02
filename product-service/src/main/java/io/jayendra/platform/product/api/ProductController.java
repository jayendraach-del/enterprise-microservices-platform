package io.jayendra.platform.product.api;

import io.jayendra.platform.product.domain.Product;
import io.jayendra.platform.product.repository.ProductRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductRepository repository;
    public ProductController(ProductRepository repository) { this.repository=repository; }

    record CreateProductRequest(@NotBlank @Size(max=160) String name,
        @NotBlank @Size(max=64) String sku, @NotNull @DecimalMin("0.01") BigDecimal price) {}
    record ProductResponse(UUID id, String name, String sku, BigDecimal price) {
        static ProductResponse from(Product p) { return new ProductResponse(p.getId(),p.getName(),p.getSku(),p.getPrice()); }
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    ProductResponse create(@Valid @RequestBody CreateProductRequest r) {
        if (repository.findAll().stream().anyMatch(p -> p.getSku().equalsIgnoreCase(r.sku())))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists");
        return ProductResponse.from(repository.save(new Product(r.name(),r.sku().toUpperCase(),r.price())));
    }
    @GetMapping("/{id}") ProductResponse get(@PathVariable UUID id) {
        return repository.findById(id).map(ProductResponse::from)
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));
    }
    @GetMapping List<ProductResponse> list() { return repository.findAll().stream().map(ProductResponse::from).toList(); }
}
