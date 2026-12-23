package com.example.servicetemplate.products.infrastructure.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import com.example.servicetemplate.products.application.exception.DuplicateProductSkuException;
import com.example.servicetemplate.products.application.exception.StaleProductVersionException;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.domain.model.Product;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.repository.ProductJpaRepository;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.repository.ProductSpecifications;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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

    @Override
    public void insert(Product product) {
        saveNow(mapper.toJpaEntity(product));
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return findActiveEntity(id).map(mapper::toDomain);
    }

    @Override
    public Page<Product> list(ListProductsQuery query) {
        return productJpaRepository.findBy(
                ProductSpecifications.activeMatching(query),
                results -> results.page(withStableOrder(query.pageable()))
        ).map(mapper::toDomain);
    }

    @Override
    public void update(Product product) {
        saveNow(mapper.toJpaEntity(product));
    }

    @Override
    @Transactional
    public boolean delete(UUID id) {
        var existing = findActiveEntity(id);
        if (existing.isEmpty()) {
            return false;
        }
        var entity = existing.orElseThrow();
        entity.markDeleted();
        saveNow(entity);
        return true;
    }

    /** Orders equal products by ID, so pages never repeat or skip one. */
    private static Pageable withStableOrder(Pageable pageable) {
        var sort = pageable.getSort().and(Sort.by(ProductJpaEntity_.ID));
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    /**
     * Inserts an entity without a version and updates any other. Hibernate rejects
     * a version that is no longer the saved one. Writes immediately, so conflicts
     * are reported here and not at commit.
     */
    private void saveNow(ProductJpaEntity entity) {
        try {
            productJpaRepository.saveAndFlush(entity);
        } catch (OptimisticLockingFailureException exception) {
            throw new StaleProductVersionException(entity.getId(), exception);
        } catch (DataIntegrityViolationException exception) {
            // Only the SKU conflict is one the client can fix. Other failures propagate
            // unchanged.
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && SKU_UNIQUE_CONSTRAINT.equals(violation.getConstraintName())
                    && UNIQUE_VIOLATION.equals(violation.getSQLState())) {
                throw new DuplicateProductSkuException(exception);
            }
            throw exception;
        }
    }

    private Optional<ProductJpaEntity> findActiveEntity(UUID id) {
        return productJpaRepository.findById(id).filter(entity -> !entity.isDeleted());
    }
}
