package com.myframework.scope;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class SingletonScope implements Scope {
    private final ConcurrentHashMap<String, Object> cache = new ConcurrentHashMap<>();

    @Override
    public Object get(String name, Supplier<Object> creator) {
        return cache.computeIfAbsent(name, k -> creator.get());
    }
}
