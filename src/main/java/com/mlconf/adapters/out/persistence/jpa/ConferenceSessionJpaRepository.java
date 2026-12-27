package com.mlconf.adapters.out.persistence.jpa;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ConferenceSessionJpaRepository extends JpaRepository<ConferenceSessionJpaEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ConferenceSessionJpaEntity s where s.id = :id")
    Optional<ConferenceSessionJpaEntity> findByIdForUpdate(UUID id);
}
