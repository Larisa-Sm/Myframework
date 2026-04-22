package com.myframework.core;

import com.myframework.annotations.MyComponent;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public class PackageScanner {
    public static Set<Class<?>> findComponentClasses(String basePackage) {
        Set<Class<?>> classes = new HashSet<>();
        String packagePath = basePackage.replace('.', '/');
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();

        try {
            Enumeration<URL> resources = classLoader.getResources(packagePath);
            while (resources.hasMoreElements()) {
                URL resource = resources.nextElement();
                if ("file".equals(resource.getProtocol())) {
                    File dir = new File(URLDecoder.decode(resource.getFile(), "UTF-8"));
                    scanDirectory(dir, basePackage, classes);
                } else if ("jar".equals(resource.getProtocol())) {
                    scanJar(resource, basePackage, classes);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Scan failed", e);
        }
        return classes;
    }

    private static void scanDirectory(File dir, String packageName, Set<Class<?>> classes) {
        if (!dir.exists()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.isDirectory()) {
                scanDirectory(file, packageName + "." + file.getName(), classes);
            } else if (file.getName().endsWith(".class")) {
                String className = packageName + "." + file.getName().replace(".class", "");
                loadClass(className, classes);
            }
        }
    }

    private static void scanJar(URL jarUrl, String packageName, Set<Class<?>> classes) throws IOException {
        JarURLConnection conn = (JarURLConnection) jarUrl.openConnection();
        try (JarFile jarFile = conn.getJarFile()) {
            Enumeration<JarEntry> entries = jarFile.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.startsWith(packageName.replace('.', '/')) && name.endsWith(".class")) {
                    String className = name.replace('/', '.').replace(".class", "");
                    loadClass(className, classes);
                }
            }
        }
    }

    private static void loadClass(String className, Set<Class<?>> classes) {
        try {
            Class<?> clazz = Class.forName(className);
            if (clazz.isAnnotationPresent(MyComponent.class)) {
                classes.add(clazz);
            }
        } catch (ClassNotFoundException ignored) {}
    }
}