package com.effcode.clean.me.rest.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Terminal fallback that records failure metadata without retaining message content.
 *
 * <p>This implementation is not a durable dead-letter store and cannot replay failed deliveries.
 * Replace it with persistent storage when delivery recovery must survive an application restart.
 */
@Component
public class LoggingEmailDeliveryFailureHandler implements EmailDeliveryFailureHandler {
    private static final Logger log = LoggerFactory.getLogger(LoggingEmailDeliveryFailureHandler.class);

    @Override
    public void deliveryExhausted(LegacyEmailPayload payload, int attempts, Throwable cause) {
        log.error("Email delivery permanently failed after {} attempt(s) for {} receiver(s)",
                attempts, payload.receivers().size(), cause);
    }
}
