package com.effcode.clean.me.rest.email.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

class EmailTest {

    @Test
    void constructsWithValidArguments() {
        Email email = new Email(Collections.singletonList("user@example.com"), "Subject", "Body");

        assertThat(email.getAddresses()).containsExactly("user@example.com");
    }

    @Test
    void rejectsNullOrEmptyAddresses() {
        assertThatThrownBy(() -> new Email(null, "Subject", "Body"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Email(Collections.<String>emptyList(), "Subject", "Body"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNullOrBlankSubject() {
        assertThatThrownBy(() -> new Email(Arrays.asList("user@example.com"), null, "Body"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Email(Arrays.asList("user@example.com"), " ", "Body"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
