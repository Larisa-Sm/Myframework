package com.myframework.annotations;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
// @MyComponent  ← УБЕРИ ЭТУ СТРОКУ!
public @interface MyController {
}