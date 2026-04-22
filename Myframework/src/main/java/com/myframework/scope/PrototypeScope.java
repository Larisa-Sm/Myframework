package com.myframework.scope;

import java.util.function.Supplier;

public class PrototypeScope implements Scope {
    @Override
    public Object get(String name, Supplier<Object> creator) {
        return creator.get();
    }
}