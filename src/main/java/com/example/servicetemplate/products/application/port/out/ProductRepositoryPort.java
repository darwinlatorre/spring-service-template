package com.example.servicetemplate.products.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.example.servicetemplate.products.application.exception.DuplicateProductSkuException;
import com.example.servicetemplate.products.application.exception.StaleProductVersionException;
import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.domain.model.Product;

import org.springframework.data.domain.Page;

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

    Page<Product> list(ListProductsQuery query);

    /**
     * Saves the changes of a product.
     *
     * @throws StaleProductVersionException
     *             if another request changed or deleted the product after it was
     *             read
     */
    void update(Product product);

    /**
     * Hides the product in its current state. Returns false if no active product
     * has the ID.
     *
     * @throws StaleProductVersionException
     *             if another request changes the product during the deletion
     */
    boolean delete(UUID id);
}
