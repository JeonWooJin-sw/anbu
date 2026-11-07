package com.anbu.elder.question;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionConfigRepository extends JpaRepository<QuestionConfig, UUID> {

    Optional<QuestionConfig> findByElderIdAndStatus(UUID elderId, QuestionConfigStatus status);

    @Query("select coalesce(max(c.version), 0) from QuestionConfig c where c.elderId = :elderId")
    int maxVersion(@Param("elderId") UUID elderId);
}
