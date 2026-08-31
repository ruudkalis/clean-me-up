package com.effcode.clean.me.rest;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
/**
 * Verify the application can start up with all bean injections.
 * </p>
 * Remove as redundant if integration tests are added
 */
class CleanMeRestApplicationTest {

  @Test
  void contextLoads() {
  }

}
