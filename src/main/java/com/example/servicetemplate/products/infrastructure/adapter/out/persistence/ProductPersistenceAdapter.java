package com.example.servicetemplate.products.infrastructure.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import com.example.servicetemplate.products.application.exception.DuplicateProductSkuException;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.domain.model.Product;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.repository.ProductJpaRepository;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.repository.ProductSpecifications;
import com.example.servicetemplate.shared.application.query.result.PageResult;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class ProductPersistenceAdapter implements ProductRepositoryPort {
    private static final String SKU_UNIQUE_CONSTRAINT = "products_sku_key";
    private static final String UNIQUE_VIOLATION = "23505";

    private final ProductJpaRepository productJpaRepository;
    private final ProductPersistenceMapper mapper;

    // This example maps the SKU constraint to a specific 409 the client can fix.
    // Other insert failures propagate unchanged.
    @Override
    public void insert(Product product) {
        var entity = mapper.toJpaEntity(product);
        try {
            productJpaRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && SKU_UNIQUE_CONSTRAINT.equals(violation.getConstraintName())
                    && UNIQUE_VIOLATION.equals(violation.getSQLState())) {
                throw new DuplicateProductSkuException(exception);
            }
            throw exception;
        }
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return findActiveEntity(id).map(mapper::toDomain);
    }

    @Override
    public PageResult<Product> list(ListProductsQuery query) {
        var page = PageRequest.of(query.page(), query.size(), Sort.by(ProductJpaEntity_.SKU));
        var slice = productJpaRepository.findBy(
                ProductSpecifications.activeMatching(query),
                results -> results.slice(page)
        );
        return new PageResult<>(
                slice.getContent().stream().map(mapper::toDomain).toList(),
                query.page(),
                query.size(),
                slice.hasNext()
        );
    }

    @Override
    @Transactional
    public boolean update(Product product) {
        var existing = findActiveEntity(product.getId());
        if (existing.isEmpty()) {
            return false;
        }
        var entity = existing.orElseThrow();
        entity.setName(product.getName());
        entity.setPrice(product.getPrice());
        return true;
    }

    @Override
    @Transactional
    public boolean delete(UUID id) {
        var existing = findActiveEntity(id);
        if (existing.isEmpty()) {
            return false;
        }
        existing.orElseThrow().markDeleted();
        return true;
    }

    private Optional<ProductJpaEntity> findActiveEntity(UUID id) {
        return productJpaRepository.findById(id).filter(entity -> !entity.isDeleted());
    }
}
