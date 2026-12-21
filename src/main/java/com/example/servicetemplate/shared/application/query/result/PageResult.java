package com.example.servicetemplate.shared.application.query.result;

import java.util.List;
import java.util.function.Function;

public record PageResult<T>(
        List<T> items,
        int page,
        int size,
        boolean hasNext
) {
    public PageResult {
        items = List.copyOf(items);
    }

    public <R> PageResult<R> map(Function<? super T, ? extends R> mapper) {
        return new PageResult<>(
                items.stream().<R>map(mapper).toList(),
                page,
                size,
                hasNext
        );
    }
}
