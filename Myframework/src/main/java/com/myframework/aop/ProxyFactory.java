package com.myframework.aop;

import net.sf.cglib.proxy.Enhancer;
import net.sf.cglib.proxy.MethodInterceptor;
import net.sf.cglib.proxy.MethodProxy;
import java.lang.reflect.Method;

public class ProxyFactory {

    public static Object createJdkProxy(Object target, java.lang.reflect.InvocationHandler handler) {
        return java.lang.reflect.Proxy.newProxyInstance(
                target.getClass().getClassLoader(),
                target.getClass().getInterfaces(),
                handler
        );
    }

    public static Object createCglibProxy(Object target, MethodInterceptor interceptor) {
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(target.getClass());
        enhancer.setCallback(interceptor);
        return enhancer.create();
    }

    public static Object createProxy(Object target, MethodInterceptor interceptor) {
        if (target.getClass().getInterfaces().length > 0) {
            return createJdkProxy(target, (proxy, method, args) ->
                    interceptor.intercept(target, method, args, null));
        } else {
            return createCglibProxy(target, interceptor);
        }
    }
}