package com.myframework.aop;

import com.myframework.annotations.*;
import com.myframework.core.MyBeanPostProcessor;
import com.myframework.jdbc.TransactionManager;
import net.sf.cglib.proxy.MethodInterceptor;
import net.sf.cglib.proxy.MethodProxy;
import java.lang.reflect.Method;
import java.util.*;

@MyComponent
public class AspectBeanPostProcessor implements MyBeanPostProcessor {

    @MyAutowired(required = false)
    private TransactionManager transactionManager;

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        List<Method> loggedMethods = new ArrayList<>();
        List<Method> txMethods = new ArrayList<>();

        for (Method m : bean.getClass().getDeclaredMethods()) {
            if (m.isAnnotationPresent(MyLogged.class)) {
                loggedMethods.add(m);
            }
            if (m.isAnnotationPresent(MyTransactional.class)) {
                txMethods.add(m);
            }
        }

        if (loggedMethods.isEmpty() && txMethods.isEmpty()) {
            return bean;
        }

        MethodInterceptor interceptor = (obj, method, args, proxy) -> {
            // Логирование
            if (loggedMethods.contains(method)) {
                System.out.println("[LOG] Вызов метода: " + method.getName());
            }

            // Транзакции
            if (txMethods.contains(method) && transactionManager != null) {
                transactionManager.begin();
                try {
                    Object result = method.invoke(bean, args);
                    transactionManager.commit();
                    return result;
                } catch (Exception e) {
                    transactionManager.rollback();
                    throw e;
                }
            }

            return method.invoke(bean, args);
        };

        return ProxyFactory.createProxy(bean, interceptor);
    }
}