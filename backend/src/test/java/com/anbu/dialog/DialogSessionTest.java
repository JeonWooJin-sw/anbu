package com.anbu.dialog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anbu.TestcontainersConfiguration;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionTrigger;
import java.time.Instant;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** dialog.api 최소 구현 — 세션 열기 · 상태 · 미응답. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DialogSessionTest {

    @Autowired DialogApi dialog;
    @Autowired JdbcTemplate jdbc;

    @Test
    void 새_세션은_WAITING이고_check_date는_서울_날짜() {
        UUID elderId = UUID.randomUUID();
        // UTC 11/22 15:30 = 서울 11/23 00:30
        UUID id = dialog.openSession(elderId, Instant.parse("2026-11-22T15:30:00Z"), SessionTrigger.SCHEDULED);

        assertThat(dialog.getSessionStatus(id)).isEqualTo(SessionStatus.WAITING);
        assertThat(jdbc.queryForObject("select check_date from sessions where id = ?", LocalDate.class, id))
                .isEqualTo(LocalDate.of(2026, 11, 23));
        assertThat(jdbc.queryForObject("select trigger from sessions where id = ?", String.class, id))
                .isEqualTo("SCHEDULED");
    }

    @Test
    void 같은_고령자_같은_시각이면_같은_세션을_돌려준다() {
        UUID elderId = UUID.randomUUID();
        Instant at = Instant.parse("2026-11-23T00:00:00Z");
        UUID first = dialog.openSession(elderId, at, SessionTrigger.SCHEDULED);

        assertThat(dialog.openSession(elderId, at, SessionTrigger.SCHEDULED)).isEqualTo(first);
        assertThat(dialog.openSession(elderId, at.plusSeconds(60), SessionTrigger.RING_NOW)).isNotEqualTo(first);
        assertThat(jdbc.queryForObject("select count(*) from sessions where elder_id = ?", Integer.class, elderId))
                .isEqualTo(2);
    }

    @Test
    void 미응답은_WAITING일_때만_바꾼다() {
        UUID id = dialog.openSession(UUID.randomUUID(), Instant.parse("2026-11-23T00:00:00Z"), SessionTrigger.SCHEDULED);
        dialog.markNoAnswer(id);
        assertThat(dialog.getSessionStatus(id)).isEqualTo(SessionStatus.NO_ANSWER);

        UUID started = dialog.openSession(UUID.randomUUID(), Instant.parse("2026-11-23T00:00:00Z"), SessionTrigger.SCHEDULED);
        jdbc.update("update sessions set status = 'IN_PROGRESS' where id = ?", started);
        dialog.markNoAnswer(started);
        assertThat(dialog.getSessionStatus(started)).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void 없는_세션은_NoSuchElementException() {
        assertThatThrownBy(() -> dialog.getSessionStatus(UUID.randomUUID()))
                .isInstanceOf(NoSuchElementException.class);
    }
}
