package com.clara.challenge.events;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<EventRecord, UUID> {

  Optional<EventRecord> findByEventId(String eventId);

  /** Returns events whose top-level metadata field {@code key} equals {@code value}. */
  @Query(
      value =
          "SELECT * FROM clarops_challenge_schema.event WHERE metadata ->> :key = :value"
              + " ORDER BY received_at DESC",
      nativeQuery = true)
  List<EventRecord> findByMetadataField(@Param("key") String key, @Param("value") String value);
}
