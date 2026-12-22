package com.example.servicetemplate.products.infrastructure.adapter.out.persistence;

import com.example.servicetemplate.products.domain.model.Product;

import org.springframework.stereotype.Component;

@Component
final class ProductPersistenceMapper {
    Product toDomain(ProductJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        return Product.builder()
                .id(entity.getId())
                .sku(entity.getSku())
                .name(entity.getName())
                .price(entity.getPrice())
                .version(entity.getVersion())
                .build();
    }

    ProductJpaEntity toJpaEntity(Product product) {
        if (product == null) {
            return null;
        }
        return ProductJpaEntity.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .price(product.getPrice())
                .version(product.getVersion())
                .build();
    }
}
