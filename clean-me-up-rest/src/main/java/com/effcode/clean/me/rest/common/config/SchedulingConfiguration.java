package com.effcode.clean.me.rest.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Enables the background sweep that retries failed deliveries. */
@Configuration
@EnableScheduling
public class SchedulingConfiguration {
}
