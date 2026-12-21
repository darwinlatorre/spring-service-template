package com.example.servicetemplate.shared.infrastructure.adapter.in.web.dto.res;

import java.util.List;
import java.util.function.Function;

import com.example.servicetemplate.shared.application.query.result.PageResult;

public record PageRes<T>(
        List<T> items,
        int page,
        int size,
        boolean hasNext
) {
    public static <S, T> PageRes<T> from(PageResult<S> result, Function<? super S, ? extends T> mapper) {
        var page = result.<T>map(mapper);
        return new PageRes<>(
                page.items(),
                page.page(),
                page.size(),
                page.hasNext()
        );
    }
}
