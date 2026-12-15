package io.jayendra.platform.inventory.service;

import io.jayendra.platform.inventory.domain.InventoryEntity;
import io.jayendra.platform.inventory.repository.InventoryRepository;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {
    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);
    private final InventoryRepository repository;

    public InventoryService(InventoryRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public InventoryEntity initialize(UUID productId, int availableQuantity) {
        try {
            InventoryEntity stock = repository.saveAndFlush(new InventoryEntity(productId, availableQuantity));
            log.info("Initialized inventory for product {} with {} units", productId, availableQuantity);
            return stock;
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && "uk_inventory_product".equals(violation.getConstraintName())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Inventory already exists", ex);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public InventoryEntity get(UUID productId) {
        return repository.findByProductId(productId)
            .orElseThrow(() -> new IllegalArgumentException("Inventory not found for product: " + productId));
    }
}
