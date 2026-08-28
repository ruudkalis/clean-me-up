package com.effcode.clean.me.rest.common.aop;

import org.aspectj.lang.annotation.Pointcut;

/** Single place where the layer pointcuts of the application are declared. */
public final class Pointcuts {

    private Pointcuts() {
        // utility
    }

    /** Any public method of a Spring {@code @Service} bean of this application. */
    @Pointcut("execution(public * com.effcode.clean.me.rest..*(..))"
            + " && within(@org.springframework.stereotype.Service *)")
    public void serviceLayer() {
        // pointcut declaration only
    }
}
