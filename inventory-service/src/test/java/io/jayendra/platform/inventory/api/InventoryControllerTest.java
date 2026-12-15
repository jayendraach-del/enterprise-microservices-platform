package io.jayendra.platform.inventory.api;

import io.jayendra.platform.inventory.domain.InventoryEntity;
import io.jayendra.platform.inventory.repository.InventoryRepository;
import io.jayendra.platform.inventory.service.InventoryService;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class InventoryControllerTest {
    private static final String PATH = "/api/v1/inventory";
    private final UUID productId = UUID.randomUUID();
    private final InventoryRepository repository = mock(InventoryRepository.class);
    private final MockMvc mvc = MockMvcBuilders
        .standaloneSetup(new InventoryController(new InventoryService(repository)))
        .setControllerAdvice(new ApiExceptionHandler()).build();

    private String request(int quantity) {
        return """
            {"productId":"%s","availableQuantity":%d}
            """.formatted(productId, quantity);
    }

    @Test
    void initializesZeroStock() throws Exception {
        when(repository.saveAndFlush(any(InventoryEntity.class))).thenAnswer(call -> call.getArgument(0));
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(request(0)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.productId").value(productId.toString()))
            .andExpect(jsonPath("$.availableQuantity").value(0))
            .andExpect(jsonPath("$.reservedQuantity").value(0));
    }

    @Test
    void rejectsNegativeStockBeforeSaving() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(request(-1)))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.details").isArray());
        verifyNoInteractions(repository);
    }

    @Test
    void duplicateProductReturnsConflict() throws Exception {
        var cause = new ConstraintViolationException("duplicate", new SQLException(), "uk_inventory_product");
        when(repository.saveAndFlush(any(InventoryEntity.class)))
            .thenThrow(new DataIntegrityViolationException("duplicate", cause));
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(request(5)))
            .andExpect(status().isConflict());
    }

    @Test
    void looksUpByProductId() throws Exception {
        when(repository.findByProductId(productId)).thenReturn(Optional.of(new InventoryEntity(productId, 12)));
        mvc.perform(get(PATH + "/{productId}", productId))
            .andExpect(status().isOk()).andExpect(jsonPath("$.availableQuantity").value(12));
    }

    @Test
    void missingInventoryReturnsNotFound() throws Exception {
        mvc.perform(get(PATH + "/{productId}", productId)).andExpect(status().isNotFound());
    }
}
