package com.example.servicetemplate.products.infrastructure.adapter.out.persistence.repository;

import java.util.UUID;

import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.ProductJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductJpaRepository
        extends
            JpaRepository<ProductJpaEntity, UUID>,
            JpaSpecificationExecutor<ProductJpaEntity> {
}
