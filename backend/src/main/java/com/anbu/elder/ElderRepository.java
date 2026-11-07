package com.anbu.elder;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ElderRepository extends JpaRepository<Elder, UUID> {

    String OWNED = "exists (select 1 from ElderMember m where m.elderId = e.id and m.guardianId = :guardianId)";

    /** 보호자 본인이 연결된 어르신만 찾는다. 없으면 남의 어르신이어도 '없음'으로 다룬다. */
    @Query("select e from Elder e where e.id = :elderId and " + OWNED)
    Optional<Elder> findOwned(@Param("elderId") UUID elderId, @Param("guardianId") UUID guardianId);

    /** 질문 구성 확정처럼 같은 어르신에 대한 동시 처리를 막아야 할 때 쓴다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Elder e where e.id = :elderId and " + OWNED)
    Optional<Elder> findOwnedForUpdate(@Param("elderId") UUID elderId, @Param("guardianId") UUID guardianId);

    @Query("select e from Elder e where " + OWNED + " order by e.createdAt")
    List<Elder> findAllOwned(@Param("guardianId") UUID guardianId);
}
