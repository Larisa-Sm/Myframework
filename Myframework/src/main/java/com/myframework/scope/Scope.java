package com.myframework.scope;

import java.util.function.Supplier;

public interface Scope {
    Object get(String name, Supplier<Object> creator);
}