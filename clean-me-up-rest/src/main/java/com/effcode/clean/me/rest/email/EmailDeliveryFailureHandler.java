package com.effcode.clean.me.rest.email;

public interface EmailDeliveryFailureHandler {

    void deliveryExhausted(LegacyEmailPayload payload, int attempts, Throwable cause);
}
