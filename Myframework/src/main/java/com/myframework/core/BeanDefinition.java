package com.myframework.core;

import com.myframework.annotations.*;
import java.lang.reflect.Field;
import java.util.*;

public class BeanDefinition {
    private final String name;
    private final Class<?> beanClass;
    private final String scope;
    private final int priority;
    private Object instance;
    private final Set<String> dependencies = new HashSet<>();

    public BeanDefinition(Class<?> clazz) {
        this.beanClass = clazz;

        MyComponent comp = clazz.getAnnotation(MyComponent.class);
        this.name = (comp != null && !comp.value().isEmpty())
                ? comp.value()
                : clazz.getSimpleName().substring(0, 1).toLowerCase() + clazz.getSimpleName().substring(1);

        MyScope scopeAnn = clazz.getAnnotation(MyScope.class);
        this.scope = (scopeAnn != null) ? scopeAnn.value() : "singleton";

        this.priority = 0;

        // Анализ зависимостей по имени бина
        for (Field f : clazz.getDeclaredFields()) {
            if (f.isAnnotationPresent(MyAutowired.class)) {
                MyQualifier qualifier = f.getAnnotation(MyQualifier.class);
                if (qualifier != null && !qualifier.value().isEmpty()) {
                    dependencies.add(qualifier.value());
                } else {
                    String dependencyName = f.getType().getSimpleName().substring(0, 1).toLowerCase() +
                            f.getType().getSimpleName().substring(1);
                    dependencies.add(dependencyName);
                }
            }
        }
    }

    public String getName() { return name; }
    public Class<?> getBeanClass() { return beanClass; }
    public String getScope() { return scope; }
    public int getPriority() { return priority; }
    public Object getInstance() { return instance; }
    public void setInstance(Object instance) { this.instance = instance; }
    public Set<String> getDependencies() { return dependencies; }
}