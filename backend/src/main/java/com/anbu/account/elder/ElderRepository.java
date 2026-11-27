package com.anbu.account.elder;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ElderRepository extends JpaRepository<Elder, UUID> {

    /** 보호자 본인의 고령자 목록을 등록 순으로 찾는다. */
    List<Elder> findAllByGuardianIdOrderByCreatedAtAsc(UUID guardianId);

    /** 보호자 본인의 고령자만 찾는다. 남의 고령자도 '없음'으로 다룬다. */
    Optional<Elder> findByIdAndGuardianId(UUID id, UUID guardianId);

    /** 같은 번호로 두 기기가 동시에 연결하지 못하게 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Elder e where e.linkCode = :code and e.linkCodeExpiresAt > :now")
    Optional<Elder> findByValidLinkCodeForUpdate(@Param("code") String code, @Param("now") Instant now);

    boolean existsByLinkCodeAndLinkCodeExpiresAtAfter(String linkCode, Instant now);

    Optional<Elder> findByDeviceTokenHash(String deviceTokenHash);

    /** 기기를 연결했는지. */
    boolean existsByIdAndDeviceTokenHashIsNotNull(UUID id);

    /** 안부 시각을 정한 고령자 전체. */
    List<Elder> findAllByCallTimeIsNotNull();
}
