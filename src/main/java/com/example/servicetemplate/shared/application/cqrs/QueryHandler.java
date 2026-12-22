package com.example.servicetemplate.shared.application.cqrs;

/** Answers one query without changing data. */
public interface QueryHandler<Q, R> {
    R handle(Q query);
}
