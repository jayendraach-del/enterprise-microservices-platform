package io.jayendra.platform.product.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "products", indexes = @Index(name = "idx_product_sku", columnList = "sku", unique = true))
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, length = 160) private String name;
    @Column(nullable = false, unique = true, length = 64) private String sku;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(nullable = false) private Instant createdAt = Instant.now();
    protected Product() {}
    public Product(String name, String sku, BigDecimal price) { this.name=name; this.sku=sku; this.price=price; }
    public UUID getId(){return id;} public String getName(){return name;}
    public String getSku(){return sku;} public BigDecimal getPrice(){return price;}
}
