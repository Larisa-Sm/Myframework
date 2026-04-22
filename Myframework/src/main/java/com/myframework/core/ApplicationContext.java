package com.myframework.core;

import com.myframework.annotations.*;
import com.myframework.scope.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ApplicationContext {
    private final Map<String, BeanDefinition> beanDefinitions = new ConcurrentHashMap<>();
    private final Map<String, Object> singletons = new ConcurrentHashMap<>();
    private final Map<String, Scope> scopes = new HashMap<>();
    private final List<MyBeanPostProcessor> beanPostProcessors = new ArrayList<>();
    private final List<String> initOrder = new ArrayList<>();

    // Конструктор для одного пакета (для обратной совместимости)
    public ApplicationContext(String basePackage) {
        this(new String[]{basePackage});
    }

    // Главный конструктор с поддержкой нескольких пакетов
    public ApplicationContext(String... basePackages) {
        System.out.println("\n==============================================================");
        System.out.println("  🚀 Запуск MyFramework ApplicationContext");
        System.out.println("  📦 Базовые пакеты: " + Arrays.toString(basePackages));
        System.out.println("==============================================================");

        // 1. Регистрация скоупов
        registerScopes();

        // 2. Сканирование компонентов из ВСЕХ пакетов
        scanComponents(basePackages);

        // 3. Проверка циклических зависимостей
        detectCircularDependencies();

        // 4. EAGER: создание всех singleton бинов
        createSingletonBeans();

        // 5. Регистрация BeanPostProcessor
        registerBeanPostProcessors();

        // 6. Инъекция зависимостей
        injectAllDependencies();

        // 7. postProcessBeforeInitialization
        applyPostProcessBeforeInitialization();

        // 8. @MyPostConstruct (в правильном порядке)
        invokePostConstructMethods();

        // 9. postProcessAfterInitialization (создание прокси)
        applyPostProcessAfterInitialization();

        System.out.println("\n==============================================================");
        System.out.println("  ✅ Контекст успешно инициализирован!");
        System.out.println("  📊 Всего бинов: " + beanDefinitions.size());
        System.out.println("==============================================================\n");
    }

    private void registerScopes() {
        scopes.put("singleton", new SingletonScope());
        scopes.put("prototype", new PrototypeScope());
        scopes.put("thread", new ThreadScope());
    }

    private void scanComponents(String... basePackages) {
        System.out.println("\n🔍 Сканирование компонентов...");
        Set<Class<?>> allComponentClasses = new HashSet<>();

        for (String basePackage : basePackages) {
            if (basePackage != null && !basePackage.isEmpty()) {
                allComponentClasses.addAll(PackageScanner.findComponentClasses(basePackage));
            }
        }

        for (Class<?> clazz : allComponentClasses) {
            BeanDefinition bd = new BeanDefinition(clazz);
            beanDefinitions.put(bd.getName(), bd);
            System.out.println("  ✓ Найден компонент: " + bd.getName() + " (" + clazz.getSimpleName() + ")");
        }
    }

    private void createSingletonBeans() {
        System.out.println("\n🏭 Создание экземпляров бинов (EAGER)...");

        for (BeanDefinition bd : beanDefinitions.values()) {
            if ("singleton".equals(bd.getScope())) {
                try {
                    Object instance = bd.getBeanClass().getDeclaredConstructor().newInstance();
                    bd.setInstance(instance);
                    singletons.put(bd.getName(), instance);
                    System.out.println("  ✓ Создан бин: " + bd.getName() + " (scope=" + bd.getScope() + ")");
                } catch (Exception e) {
                    throw new RuntimeException("Failed to create bean " + bd.getName(), e);
                }
            }
        }
    }

    private void registerBeanPostProcessors() {
        System.out.println("\n⚙️ Регистрация BeanPostProcessor...");
        for (BeanDefinition bd : beanDefinitions.values()) {
            if (MyBeanPostProcessor.class.isAssignableFrom(bd.getBeanClass())) {
                Object processor = getBean(bd.getName());
                beanPostProcessors.add((MyBeanPostProcessor) processor);
                System.out.println("  ✓ Зарегистрирован процессор: " + bd.getName());
            }
        }
    }

    private void injectAllDependencies() {
        System.out.println("\n🔗 Внедрение зависимостей...");
        for (BeanDefinition bd : beanDefinitions.values()) {
            Object bean = getBean(bd.getName());
            if (bean == null) continue;
            injectDependencies(bean);
        }
    }

    private void injectDependencies(Object bean) {
        Class<?> clazz = bean.getClass();
        for (Field field : clazz.getDeclaredFields()) {
            if (field.isAnnotationPresent(MyAutowired.class)) {
                Object dependency = resolveDependency(field);
                field.setAccessible(true);
                try {
                    field.set(bean, dependency);
                    System.out.println("  ✓ Внедрено: " + bean.getClass().getSimpleName() + "." + field.getName());
                } catch (IllegalAccessException e) {
                    throw new RuntimeException("Injection failed", e);
                }
            }
        }
    }

    private Object resolveDependency(Field field) {
        Class<?> type = field.getType();
        MyQualifier qualifier = field.getAnnotation(MyQualifier.class);

        if (qualifier != null) {
            String name = qualifier.value();
            Object bean = getBean(name);
            if (bean == null) {
                throw new RuntimeException("No bean with qualifier " + name);
            }
            return bean;
        }

        List<String> candidates = new ArrayList<>();
        for (BeanDefinition bd : beanDefinitions.values()) {
            if (type.isAssignableFrom(bd.getBeanClass())) {
                candidates.add(bd.getName());
            }
        }

        if (candidates.isEmpty()) {
            throw new RuntimeException("No bean of type " + type.getName());
        }
        if (candidates.size() > 1) {
            throw new RuntimeException("Multiple beans of type " + type.getName() + " use @MyQualifier");
        }

        return getBean(candidates.get(0));
    }

    private void applyPostProcessBeforeInitialization() {
        System.out.println("\n🔄 postProcessBeforeInitialization...");
        for (BeanDefinition bd : beanDefinitions.values()) {
            Object bean = getBean(bd.getName());
            if (bean == null) continue;
            for (MyBeanPostProcessor processor : beanPostProcessors) {
                bean = processor.postProcessBeforeInitialization(bean, bd.getName());
            }
        }
    }

    private void buildInitOrder() {
        Map<String, Set<String>> graph = new HashMap<>();

        for (BeanDefinition bd : beanDefinitions.values()) {
            Set<String> validDeps = new HashSet<>();
            for (String dep : bd.getDependencies()) {
                if (beanDefinitions.containsKey(dep)) {
                    validDeps.add(dep);
                }
            }
            graph.put(bd.getName(), validDeps);
        }

        Set<String> visited = new HashSet<>();
        Set<String> temp = new HashSet<>();
        List<String> order = new ArrayList<>();

        for (String name : graph.keySet()) {
            if (!visited.contains(name)) {
                dfsInitOrder(name, graph, visited, temp, order);
            }
        }

        initOrder.clear();
        initOrder.addAll(order);
    }

    private void dfsInitOrder(String name, Map<String, Set<String>> graph,
                              Set<String> visited, Set<String> temp, List<String> order) {
        if (temp.contains(name)) {
            throw new RuntimeException("Cycle in initialization order: " + name);
        }
        if (visited.contains(name)) return;

        temp.add(name);
        Set<String> deps = graph.get(name);
        if (deps != null) {
            for (String dep : deps) {
                dfsInitOrder(dep, graph, visited, temp, order);
            }
        }
        temp.remove(name);
        visited.add(name);
        order.add(name);
    }

    private void invokePostConstructMethods() {
        System.out.println("\n🚀 Вызов @MyPostConstruct...");
        buildInitOrder();

        for (String name : initOrder) {
            Object bean = getBean(name);
            if (bean == null) {
                System.out.println("  ⚠️ Бин '" + name + "' не найден, пропускаем");
                continue;
            }
            invokePostConstruct(bean);
        }
    }

    private void invokePostConstruct(Object bean) {
        if (bean == null) return;

        for (Method m : bean.getClass().getDeclaredMethods()) {
            if (m.isAnnotationPresent(MyPostConstruct.class)) {
                try {
                    m.setAccessible(true);
                    m.invoke(bean);
                    System.out.println("  ✓ Вызван @PostConstruct: " + bean.getClass().getSimpleName() + "." + m.getName() + "()");
                } catch (Exception e) {
                    throw new RuntimeException("PostConstruct failed for " + bean.getClass().getSimpleName(), e);
                }
            }
        }
    }

    private void applyPostProcessAfterInitialization() {
        System.out.println("\n🎭 postProcessAfterInitialization (создание прокси)...");
        for (BeanDefinition bd : beanDefinitions.values()) {
            Object bean = getBean(bd.getName());
            if (bean == null) continue;

            for (MyBeanPostProcessor processor : beanPostProcessors) {
                bean = processor.postProcessAfterInitialization(bean, bd.getName());
            }
            if (bean != getBean(bd.getName())) {
                if ("singleton".equals(bd.getScope())) {
                    singletons.put(bd.getName(), bean);
                }
                bd.setInstance(bean);
                System.out.println("  ✓ Бин заменён на прокси: " + bd.getName());
            }
        }
    }

    public Object getBean(String name) {
        BeanDefinition bd = beanDefinitions.get(name);
        if (bd == null) return null;
        Scope scope = scopes.get(bd.getScope());
        if (scope == null) return null;

        return scope.get(name, () -> {
            try {
                return bd.getBeanClass().getDeclaredConstructor().newInstance();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> type) {
        for (BeanDefinition bd : beanDefinitions.values()) {
            if (type.isAssignableFrom(bd.getBeanClass())) {
                return (T) getBean(bd.getName());
            }
        }
        return null;
    }

    public List<Object> getBeansOfType(Class<?> type) {
        List<Object> result = new ArrayList<>();
        for (BeanDefinition bd : beanDefinitions.values()) {
            Object bean = getBean(bd.getName());
            if (bean != null && type.isAssignableFrom(bean.getClass())) {
                result.add(bean);
            }
        }
        return result;
    }

    /**
     * Возвращает бины указанного типа, учитывая прокси.
     * Прокси CGLIB могут скрывать исходный класс, этот метод смотрит на суперкласс.
     */
    public List<Object> getBeansOfTypeWithOriginalClass(Class<?> type) {
        List<Object> result = new ArrayList<>();
        for (BeanDefinition bd : beanDefinitions.values()) {
            Object bean = getBean(bd.getName());
            if (bean == null) continue;

            Class<?> targetClass = getOriginalClass(bean);
            if (type.isAssignableFrom(targetClass)) {
                result.add(bean);
            }
        }
        return result;
    }

    /**
     * Получает исходный класс объекта, обходя прокси CGLIB.
     */
    private Class<?> getOriginalClass(Object bean) {
        Class<?> clazz = bean.getClass();
        if (clazz.getName().contains("$$")) {
            return clazz.getSuperclass();
        }
        return clazz;
    }

    public List<String> getBeanNames() {
        return new ArrayList<>(beanDefinitions.keySet());
    }

    private void detectCircularDependencies() {
        Set<String> visited = new HashSet<>();
        Set<String> stack = new HashSet<>();
        for (String name : beanDefinitions.keySet()) {
            if (!visited.contains(name)) {
                detectCycle(name, visited, stack, new ArrayList<>());
            }
        }
        System.out.println("  ✓ Циклических зависимостей не обнаружено");
    }

    private void detectCycle(String name, Set<String> visited, Set<String> stack, List<String> path) {
        BeanDefinition bd = beanDefinitions.get(name);
        if (bd == null) return;

        if (stack.contains(name)) {
            path.add(name);
            throw new RuntimeException("Circular dependency: " + String.join(" -> ", path));
        }
        if (visited.contains(name)) return;

        visited.add(name);
        stack.add(name);
        path.add(name);

        for (String dep : bd.getDependencies()) {
            if (beanDefinitions.containsKey(dep)) {
                detectCycle(dep, visited, stack, path);
            }
        }

        stack.remove(name);
        path.remove(path.size() - 1);
    }

    public void close() {
        System.out.println("\n💀 Завершение работы контейнера...");
        List<String> reverseOrder = new ArrayList<>(initOrder);
        Collections.reverse(reverseOrder);
        for (String name : reverseOrder) {
            Object bean = getBean(name);
            if (bean == null) continue;
            for (Method m : bean.getClass().getDeclaredMethods()) {
                if (m.isAnnotationPresent(MyPreDestroy.class)) {
                    try {
                        m.setAccessible(true);
                        m.invoke(bean);
                        System.out.println("  ✓ Вызван @PreDestroy: " + bean.getClass().getSimpleName() + "." + m.getName() + "()");
                    } catch (Exception ignored) {}
                }
            }
        }
    }
}