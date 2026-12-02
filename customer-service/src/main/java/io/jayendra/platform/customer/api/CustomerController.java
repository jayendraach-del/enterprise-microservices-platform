package io.jayendra.platform.customer.api;

import io.jayendra.platform.customer.domain.Customer;
import io.jayendra.platform.customer.repository.CustomerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {
    private final CustomerRepository repository;
    public CustomerController(CustomerRepository repository) { this.repository = repository; }

    record CreateCustomerRequest(@NotBlank @Size(max=120) String name,
                                 @NotBlank @Email @Size(max=180) String email) {}
    record CustomerResponse(UUID id, String name, String email) {
        static CustomerResponse from(Customer c) { return new CustomerResponse(c.getId(), c.getName(), c.getEmail()); }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CustomerResponse create(@Valid @RequestBody CreateCustomerRequest request) {
        if (repository.findAll().stream().anyMatch(c -> c.getEmail().equalsIgnoreCase(request.email())))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        return CustomerResponse.from(repository.save(new Customer(request.name(), request.email().toLowerCase())));
    }

    @GetMapping("/{id}")
    CustomerResponse get(@PathVariable UUID id) {
        return repository.findById(id).map(CustomerResponse::from)
            .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + id));
    }

    @GetMapping
    List<CustomerResponse> list() { return repository.findAll().stream().map(CustomerResponse::from).toList(); }
}
