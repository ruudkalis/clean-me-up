package com.effcode.clean.me.rest.validation;

import com.effcode.clean.me.rest.contract.SendEmailRequest;
import com.effcode.clean.me.rest.exception.InvalidEmailRequestException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class EmailRequestPolicy {
    private static final int MAX_RECEIVERS = 100;
    private static final int MAX_EMAIL_ADDRESS_LENGTH = 254;
    private static final int MAX_SUBJECT_LENGTH = 255;
    private static final int MAX_BODY_LENGTH = 65_000;
    private static final Pattern EMAIL_ADDRESS = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?"
                    + "(?:\\.[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?)+$",
            Pattern.CASE_INSENSITIVE);

    public void validate(SendEmailRequest request) {
        List<String> violations = new ArrayList<>();

        if (request == null) {
            throw new InvalidEmailRequestException(List.of("request must be provided"));
        }

        validateReceivers(request.receivers(), violations);
        validateSubject(request.subject(), violations);
        validateBody(request.body(), violations);

        if (!violations.isEmpty()) {
            throw new InvalidEmailRequestException(violations);
        }
    }

    private void validateReceivers(List<String> receivers, List<String> violations) {
        if (receivers == null || receivers.isEmpty()) {
            violations.add("receivers must contain at least one address");
            return;
        }

        if (receivers.size() > MAX_RECEIVERS) {
            violations.add("receivers must contain at most " + MAX_RECEIVERS + " addresses");
        }

        Set<String> uniqueReceivers = new HashSet<>();
        for (int index = 0; index < receivers.size(); index++) {
            String receiver = receivers.get(index);
            String field = "receivers[" + index + "]";

            if (!StringUtils.hasText(receiver)) {
                violations.add(field + " must not be blank");
                continue;
            }
            if (receiver.length() > MAX_EMAIL_ADDRESS_LENGTH) {
                violations.add(field + " must contain at most " + MAX_EMAIL_ADDRESS_LENGTH + " characters");
            }
            if (!EMAIL_ADDRESS.matcher(receiver).matches()) {
                violations.add(field + " must be a valid email address");
            }
            if (!uniqueReceivers.add(receiver.toLowerCase(Locale.ROOT))) {
                violations.add(field + " duplicates another receiver");
            }
        }
    }

    private void validateSubject(String subject, List<String> violations) {
        if (!StringUtils.hasText(subject)) {
            violations.add("subject must not be blank");
            return;
        }
        if (subject.length() > MAX_SUBJECT_LENGTH) {
            violations.add("subject must contain at most " + MAX_SUBJECT_LENGTH + " characters");
        }
        if (subject.indexOf('\r') >= 0 || subject.indexOf('\n') >= 0) {
            violations.add("subject must not contain line breaks");
        }
    }

    private void validateBody(String body, List<String> violations) {
        if (!StringUtils.hasText(body)) {
            violations.add("body must not be blank");
            return;
        }
        if (body.length() > MAX_BODY_LENGTH) {
            violations.add("body must contain at most " + MAX_BODY_LENGTH + " characters");
        }
    }
}
