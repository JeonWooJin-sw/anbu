package com.anbu.summary.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.anbu.account.api.AccountApi;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 03-spec §8.2 음성 임시 주소: 통화 종료 48시간 뒤 · 녹음 버킷이 없을 때는 null. */
class CheckResultServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 12);
    private static final Instant ENDED_AT = Instant.parse("2026-11-12T00:04:51Z");
    private static final UUID ELDER = UUID.randomUUID();

    @Test
    void 통화_종료_48시간이_지나면_두_주소_모두_null() {
        FakeRecords records = new FakeRecords(true);

        assertThat(answerAt(records, ENDED_AT.plus(Duration.ofHours(48)).plusSeconds(1)).audioUrl()).isNull();
        assertThat(answerAt(records, ENDED_AT.plus(Duration.ofHours(48)).plusSeconds(1)).questionAudioUrl()).isNull();

        // 48시간 안이면 키마다 주소를 준다
        assertThat(answerAt(records, ENDED_AT.plus(Duration.ofHours(47))).audioUrl()).isEqualTo("https://s3/rec-key");
        assertThat(answerAt(records, ENDED_AT.plus(Duration.ofHours(47))).questionAudioUrl())
                .isEqualTo("https://s3/q-key");
    }

    @Test
    void 녹음_버킷이_없으면_두_주소_모두_null() {
        FakeRecords records = new FakeRecords(false);

        assertThat(answerAt(records, ENDED_AT.plusSeconds(60)).audioUrl()).isNull();
        assertThat(answerAt(records, ENDED_AT.plusSeconds(60)).questionAudioUrl()).isNull();
    }

    private CheckResultDtos.CheckResultResponse.AnswerView answerAt(FakeRecords records, Instant now) {
        AccountApi account = mock(AccountApi.class);
        UUID guardian = UUID.randomUUID();
        when(account.currentGuardianId()).thenReturn(guardian);
        when(account.isGuardianOf(guardian, ELDER)).thenReturn(true);
        CheckResultService service = new CheckResultService(account, records, mock(CheckOpens.class),
                mock(WrongResultMarks.class), Clock.fixed(now, ZoneOffset.UTC));
        return service.getCheckResult(ELDER, DAY).answers().getFirst();
    }

    private static class FakeRecords implements CheckRecords {
        private final boolean hasBucket;

        FakeRecords(boolean hasBucket) {
            this.hasBucket = hasBucket;
        }

        @Override
        public Optional<Session> lastSessionOn(UUID elderId, LocalDate date) {
            return Optional.of(new Session(UUID.randomUUID(), SessionStatus.COMPLETED, SessionResult.NORMAL,
                    Instant.parse("2026-11-12T00:01:12Z"), ENDED_AT, null, null,
                    List.of(new Answer(1, Category.PAIN, "아픈 곳은 없으세요?", "괜찮아요", QuestionResult.NORMAL,
                            null, "rec-key", "q-key"))));
        }

        @Override
        public Optional<String> temporaryAudioUrl(String audioKey, Duration validFor) {
            return hasBucket ? Optional.of("https://s3/" + audioKey) : Optional.empty();
        }
    }
}
