package com.effcode.clean.me.rest.common.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.dao.DataAccessException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.effcode.clean.me.rest.common.error.ApplicationException;
import com.effcode.clean.me.rest.email.error.EmailDeliveryException;

/**
 * Cross-cutting error handling for the service layer.
 *
 * <p>The legacy support module reports problems with unchecked, untyped
 * exceptions. Instead of sprinkling {@code try/catch} blocks over every service
 * method, this aspect logs the failure once and translates anything unexpected
 * into an {@link EmailDeliveryException}, which
 * {@link com.effcode.clean.me.rest.common.error.GlobalExceptionHandler} then maps
 * onto an HTTP status.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ServiceExceptionTranslationAspect {

    private static final Logger LOG = LoggerFactory.getLogger(ServiceExceptionTranslationAspect.class);

    @Around("com.effcode.clean.me.rest.common.aop.Pointcuts.serviceLayer()")
    public Object translateExceptions(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            return joinPoint.proceed();
        } catch (ApplicationException known) {
            // Already a meaningful domain failure - log once, do not re-wrap.
            LOG.error("{} failed: {}", signatureOf(joinPoint), known.getMessage(), known);
            throw known;
        } catch (DataAccessException data) {
            // A database problem is not a transport problem - let it keep its type
            // so callers can react to it (an idempotency race, for one).
            LOG.warn("{} hit a data access failure: {}", signatureOf(joinPoint), data.getMessage());
            throw data;
        } catch (IllegalArgumentException | NullPointerException programming) {
            // Bad arguments are a caller problem; let the advice map them to 4xx.
            LOG.warn("{} rejected its arguments: {}", signatureOf(joinPoint), programming.getMessage());
            throw programming;
        } catch (RuntimeException unexpected) {
            LOG.error("{} failed unexpectedly", signatureOf(joinPoint), unexpected);
            throw new EmailDeliveryException(
                    "Mail transport failed during " + signatureOf(joinPoint), unexpected);
        }
    }

    private String signatureOf(ProceedingJoinPoint joinPoint) {
        return joinPoint.getSignature().toShortString();
    }
}
