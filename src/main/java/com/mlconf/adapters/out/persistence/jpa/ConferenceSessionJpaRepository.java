package com.mlconf.adapters.out.persistence.jpa;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConferenceSessionJpaRepository extends JpaRepository<ConferenceSessionJpaEntity, UUID> {

    /** One query for the whole list, whatever its size. */
    @Query("""
            select s.id as id, s.status as status, s.createdAt as createdAt, s.finalizedAt as finalizedAt,
                   (select count(i) from ConferenceItemJpaEntity i where i.sessionId = s.id) as expected,
                   (select count(i) from ConferenceItemJpaEntity i where i.sessionId = s.id and i.state = 'CONFIRMED') as confirmed,
                   (select count(e) from ExtraScanJpaEntity e where e.sessionId = s.id) as extras
            from ConferenceSessionJpaEntity s
            order by s.createdAt desc, s.id""")
    List<SummaryRow> findRecent(Limit limit);

    interface SummaryRow {
        UUID getId();

        String getStatus();

        Instant getCreatedAt();

        Instant getFinalizedAt();

        long getExpected();

        long getConfirmed();

        long getExtras();
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ConferenceSessionJpaEntity s where s.id = :id")
    Optional<ConferenceSessionJpaEntity> findByIdForUpdate(UUID id);
}
