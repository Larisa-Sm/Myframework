package com.myframework.web;

import com.myframework.annotations.*;
import com.myframework.core.ApplicationContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.*;

@MyComponent
public class DispatcherServlet {

    private final Map<String, HandlerMethod> mappings = new HashMap<>();
    private final ObjectMapper jsonMapper = new ObjectMapper();
    private final XmlMapper xmlMapper = new XmlMapper();

    public DispatcherServlet() {
        System.out.println("  📋 DispatcherServlet создан");
    }

    public void initMappings(ApplicationContext context) {
        System.out.println("\n📋 Сборка маппинга контроллеров...");

        List<Object> controllers = context.getBeansOfType(Object.class);

        for (Object controller : controllers) {
            Class<?> targetClass = getTargetClass(controller);

            if (targetClass.isAnnotationPresent(MyController.class)) {
                System.out.println("  ✓ Найден контроллер: " + targetClass.getSimpleName());
                for (Method method : targetClass.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(MyRequestMapping.class)) {
                        MyRequestMapping rm = method.getAnnotation(MyRequestMapping.class);
                        String httpMethod = rm.method().toUpperCase();
                        String path = rm.value();
                        String key = httpMethod + " " + path;

                        HandlerMethod hm = new HandlerMethod(controller, method);
                        hm.pattern = path;
                        hm.httpMethod = httpMethod;
                        mappings.put(key, hm);

                        System.out.println("    ✓ " + key + " → " + method.getName());
                    }
                }
            }
        }

        System.out.println("  📋 Всего эндпоинтов: " + mappings.size());
    }

    private Class<?> getTargetClass(Object bean) {
        Class<?> clazz = bean.getClass();
        if (clazz.getName().contains("$$")) {
            return clazz.getSuperclass();
        }
        return clazz;
    }

    public String dispatch(String method, String path, String query, String body, String acceptHeader) {
        method = method.toUpperCase();
        System.out.println("\n📨 " + method + " " + path);
        System.out.println("  Accept: " + acceptHeader);

        HandlerMethod handler = findHandler(method, path);

        if (handler == null) {
            System.out.println("  ❌ 404 Not Found");
            return formatError("404 Not Found", acceptHeader);
        }

        try {
            Map<String, String> pathVariables = extractPathVariables(handler.pattern, path);
            Map<String, String> queryParams = parseQuery(query);
            Object[] args = prepareArguments(handler.method, body, queryParams, pathVariables, getRequestFormat(acceptHeader));

            Object result = handler.method.invoke(handler.controller, args);

            String response = formatResponse(result, acceptHeader);
            System.out.println("  ✅ Ответ отправлен (" + getResponseFormat(acceptHeader) + ")");
            return response;

        } catch (Exception e) {
            System.err.println("  ❌ Ошибка: " + e.getMessage());
            e.printStackTrace();
            return formatError(e.getMessage(), acceptHeader);
        }
    }

    private String getRequestFormat(String acceptHeader) {
        if (acceptHeader != null && acceptHeader.contains("application/xml")) {
            return "xml";
        }
        return "json";
    }

    private String getResponseFormat(String acceptHeader) {
        if (acceptHeader != null && acceptHeader.contains("application/xml")) {
            return "XML";
        }
        return "JSON";
    }

    private String formatResponse(Object result, String acceptHeader) {
        try {
            if (acceptHeader != null && acceptHeader.contains("application/xml")) {
                return xmlMapper.writeValueAsString(result);
            } else {
                return jsonMapper.writeValueAsString(result);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize response", e);
        }
    }

    private String formatError(String message, String acceptHeader) {
        Map<String, String> error = Map.of("error", message);
        try {
            if (acceptHeader != null && acceptHeader.contains("application/xml")) {
                return xmlMapper.writeValueAsString(error);
            } else {
                return jsonMapper.writeValueAsString(error);
            }
        } catch (Exception e) {
            return "{\"error\":\"" + message + "\"}";
        }
    }

    private HandlerMethod findHandler(String method, String path) {
        String exactKey = method + " " + path;
        if (mappings.containsKey(exactKey)) {
            return mappings.get(exactKey);
        }

        for (HandlerMethod hm : mappings.values()) {
            if (hm.httpMethod.equals(method) && matchesPattern(hm.pattern, path)) {
                return hm;
            }
        }
        return null;
    }

    private boolean matchesPattern(String pattern, String path) {
        String[] patternParts = pattern.split("/");
        String[] pathParts = path.split("/");

        if (patternParts.length != pathParts.length) {
            return false;
        }

        for (int i = 0; i < patternParts.length; i++) {
            if (patternParts[i].startsWith("{") && patternParts[i].endsWith("}")) {
                continue;
            }
            if (!patternParts[i].equals(pathParts[i])) {
                return false;
            }
        }
        return true;
    }

    private Map<String, String> extractPathVariables(String pattern, String path) {
        Map<String, String> variables = new HashMap<>();
        String[] patternParts = pattern.split("/");
        String[] pathParts = path.split("/");

        for (int i = 0; i < patternParts.length; i++) {
            if (patternParts[i].startsWith("{") && patternParts[i].endsWith("}")) {
                String varName = patternParts[i].substring(1, patternParts[i].length() - 1);
                variables.put(varName, pathParts[i]);
                System.out.println("  📍 PathVariable " + varName + " = " + pathParts[i]);
            }
        }
        return variables;
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query != null && !query.isEmpty()) {
            for (String pair : query.split("&")) {
                String[] kv = pair.split("=");
                if (kv.length == 2) {
                    params.put(kv[0], kv[1]);
                }
            }
        }
        return params;
    }

    private Object[] prepareArguments(Method method, String body, Map<String, String> queryParams,
                                      Map<String, String> pathVariables, String format) {
        Parameter[] parameters = method.getParameters();
        Object[] args = new Object[parameters.length];

        for (int i = 0; i < parameters.length; i++) {
            Parameter param = parameters[i];

            if (param.isAnnotationPresent(MyRequestBody.class)) {
                try {
                    System.out.println("  📥 Body (" + format.toUpperCase() + "): " + body);
                    if ("xml".equals(format)) {
                        args[i] = xmlMapper.readValue(body, param.getType());
                    } else {
                        args[i] = jsonMapper.readValue(body, param.getType());
                    }
                    System.out.println("  📥 Десериализован: " + args[i]);
                } catch (Exception e) {
                    System.err.println("  ❌ Ошибка десериализации: " + e.getMessage());
                    args[i] = null;
                }
            }
            else if (param.isAnnotationPresent(MyRequestParam.class)) {
                MyRequestParam rp = param.getAnnotation(MyRequestParam.class);
                String value = queryParams.get(rp.value());
                args[i] = convertValue(value, param.getType());
                System.out.println("  📍 RequestParam " + rp.value() + " = " + args[i]);
            }
            else if (param.isAnnotationPresent(MyPathVariable.class)) {
                MyPathVariable pv = param.getAnnotation(MyPathVariable.class);
                String value = pathVariables.get(pv.value());
                args[i] = convertValue(value, param.getType());
                System.out.println("  📍 PathVariable " + pv.value() + " = " + args[i]);
            }
        }
        return args;
    }

    private Object convertValue(String value, Class<?> targetType) {
        if (value == null) return null;
        if (targetType == String.class) return value;
        if (targetType == Long.class || targetType == long.class) return Long.valueOf(value);
        if (targetType == Integer.class || targetType == int.class) return Integer.valueOf(value);
        if (targetType == Boolean.class || targetType == boolean.class) return Boolean.valueOf(value);
        if (targetType == Double.class || targetType == double.class) return Double.valueOf(value);
        return value;
    }

    static class HandlerMethod {
        Object controller;
        Method method;
        String pattern;
        String httpMethod;

        HandlerMethod(Object controller, Method method) {
            this.controller = controller;
            this.method = method;
        }
    }
}