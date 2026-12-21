package com.example.servicetemplate.products.infrastructure.adapter.out.persistence.repository;

import java.util.ArrayList;

import jakarta.persistence.criteria.Predicate;

import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.ProductJpaEntity;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.ProductJpaEntity_;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import org.springframework.data.jpa.domain.PredicateSpecification;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ProductSpecifications {
    public static PredicateSpecification<ProductJpaEntity> activeMatching(ListProductsQuery filters) {
        return (product, criteria) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(criteria.isFalse(product.get(ProductJpaEntity_.deleted)));
            if (filters.sku() != null) {
                predicates.add(criteria.equal(product.get(ProductJpaEntity_.sku), filters.sku()));
            }
            if (filters.name() != null) {
                predicates.add(
                        criteria.like(
                                criteria.lower(product.get(ProductJpaEntity_.name)),
                                criteria.lower(criteria.literal(containsLiteral(filters.name()))),
                                '!'
                        )
                );
            }
            if (filters.minPrice() != null) {
                predicates.add(criteria.greaterThanOrEqualTo(product.get(ProductJpaEntity_.price), filters.minPrice()));
            }
            if (filters.maxPrice() != null) {
                predicates.add(criteria.lessThanOrEqualTo(product.get(ProductJpaEntity_.price), filters.maxPrice()));
            }
            return criteria.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String containsLiteral(String value) {
        return "%" + value.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
