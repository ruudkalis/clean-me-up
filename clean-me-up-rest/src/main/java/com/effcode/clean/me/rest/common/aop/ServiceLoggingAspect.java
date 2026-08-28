package com.effcode.clean.me.rest.common.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Timing/trace logging for the service layer. Runs inside the exception
 * translation aspect so that it only measures successful and failed calls
 * without interfering with the translation itself.
 */
@Aspect
@Component
@Order(10)
public class ServiceLoggingAspect {

    private static final Logger LOG = LoggerFactory.getLogger(ServiceLoggingAspect.class);

    @Around("com.effcode.clean.me.rest.common.aop.Pointcuts.serviceLayer()")
    public Object logDuration(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!LOG.isDebugEnabled()) {
            return joinPoint.proceed();
        }
        long startedAt = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long millis = (System.nanoTime() - startedAt) / 1_000_000L;
            LOG.debug("{} took {} ms", joinPoint.getSignature().toShortString(), millis);
        }
    }
}
