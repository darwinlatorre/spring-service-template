package com.example.servicetemplate.products.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.example.servicetemplate.products.application.exception.DuplicateProductSkuException;
import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.domain.model.Product;
import com.example.servicetemplate.shared.application.query.result.PageResult;

public interface ProductRepositoryPort {
    /**
     * Inserts a new product.
     *
     * @throws DuplicateProductSkuException
     *             if another product already reserves the SKU, even if that product
     *             was deleted logically
     */
    void insert(Product product);

    Optional<Product> findById(UUID id);

    default PageResult<Product> list(int page, int size) {
        return list(new ListProductsQuery(page, size));
    }

    PageResult<Product> list(ListProductsQuery query);

    boolean update(Product product);

    boolean delete(UUID id);
}
