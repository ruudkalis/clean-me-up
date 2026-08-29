package com.effcode.clean.me.rest.email.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.effcode.clean.me.rest.email.domain.DeliveryStatus;

@Repository
public interface EmailMessageRepository extends JpaRepository<EmailMessage, String> {

    /** Looks a submission up by the de-duplication key its client supplied. */
    Optional<EmailMessage> findByIdempotencyKey(String idempotencyKey);

    /** Messages whose next delivery attempt is due, oldest first. */
    @Query("select m from EmailMessage m where m.status = :status and m.nextAttemptAt <= :now"
            + " order by m.nextAttemptAt asc")
    List<EmailMessage> findDueForRetry(@Param("status") DeliveryStatus status, @Param("now") Instant now,
            Pageable pageable);
}
