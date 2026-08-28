package com.effcode.clean.me.rest.email.submission;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UuidMessageIdGeneratorTest {

    private final UuidMessageIdGenerator generator = new UuidMessageIdGenerator();

    @Test
    @DisplayName("produces parsable, unique ids")
    void producesUniqueUuids() {
        String first = generator.nextId();
        String second = generator.nextId();

        assertThat(UUID.fromString(first)).isNotNull();
        assertThat(first).isNotEqualTo(second);
    }
}
