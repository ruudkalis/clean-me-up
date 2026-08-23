package com.effcode.clean.me.rest.contract;

import com.effcode.clean.me.rest.contract.enums.EmailDeliveryStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Current delivery status for an accepted email request")
public record EmailStatusResponse(
        @Schema(description = "Identifier used to retrieve this status", example = "b4b16ac9-fc5b-4d4a-8c36-1e22cbe243be") String id,
        @Schema(description = "Current state of the email delivery", example = "QUEUED") EmailDeliveryStatus status) {
}
