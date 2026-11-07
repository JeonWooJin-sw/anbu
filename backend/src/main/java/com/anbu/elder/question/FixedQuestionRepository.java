package com.anbu.elder.question;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FixedQuestionRepository extends JpaRepository<FixedQuestion, UUID> {

    List<FixedQuestion> findByElderIdAndStatusNotOrderByCreatedAt(UUID elderId, FixedQuestionStatus status);

    List<FixedQuestion> findByElderIdAndStatusOrderByCreatedAt(UUID elderId, FixedQuestionStatus status);

    long countByElderIdAndStatus(UUID elderId, FixedQuestionStatus status);

    Optional<FixedQuestion> findByIdAndElderId(UUID id, UUID elderId);
}
