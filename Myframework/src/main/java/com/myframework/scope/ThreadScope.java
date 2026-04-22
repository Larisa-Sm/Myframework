package com.myframework.scope;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class ThreadScope implements Scope {
    private final ThreadLocal<Map<String, Object>> threadLocal = ThreadLocal.withInitial(HashMap::new);

    @Override
    public Object get(String name, Supplier<Object> creator) {
        Map<String, Object> map = threadLocal.get();
        return map.computeIfAbsent(name, k -> creator.get());
    }
}