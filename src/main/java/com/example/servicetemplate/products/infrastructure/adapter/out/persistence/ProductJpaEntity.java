package com.example.servicetemplate.products.infrastructure.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductJpaEntity implements Persistable<UUID> {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 64)
    private String sku;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Setter(AccessLevel.NONE)
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Setter(AccessLevel.NONE)
    @Column(nullable = false)
    private Long version;

    @Setter(AccessLevel.NONE)
    @Column(nullable = false)
    private boolean deleted;

    @Builder
    public ProductJpaEntity(
            UUID id,
            String sku,
            String name,
            BigDecimal price) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.price = price;
    }

    @Override
    public boolean isNew() {
        return version == null;
    }

    void markDeleted() {
        deleted = true;
    }

    // If insert-time defaults are needed, call initDefaults() from a @PrePersist
    // callback. Leave createdAt and version to Hibernate.
}
