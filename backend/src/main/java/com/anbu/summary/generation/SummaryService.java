package com.anbu.summary.generation;

import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionRecord;
import com.anbu.summary.api.Summary;
import com.anbu.summary.api.SummaryApi;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * 세션 종료 뒤 질문·대답 기록을 LLM 1회 호출로 요약해 {@code summaries}에 저장한다.
 * LLM 호출 중에는 DB 트랜잭션을 잡지 않는다. 실패하면 예외가 비동기 실행기로 나가고 아무것도 저장하지 않는다.
 */
@Service
class SummaryService implements SummaryApi {

    static final String PROMPT = "catalog/prompts/summary.v1.txt";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @JsonIgnoreProperties(ignoreUnknown = true)
    record LlmSummary(String oneLine, String summary) {
    }

    private final DialogApi dialog;
    private final LlmProvider llm;
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final String prompt;

    SummaryService(DialogApi dialog, LlmProvider llm, JdbcTemplate jdbc, Clock clock) {
        this.dialog = dialog;
        this.llm = llm;
        this.jdbc = jdbc;
        this.clock = clock;
        this.prompt = readResource(PROMPT);
    }

    @Async
    @Override
    public void summarize(UUID sessionId) {
        SessionRecord record = dialog.getSession(sessionId).orElseThrow();
        StringBuilder answers = new StringBuilder();
        for (SessionRecord.Answer answer : record.answers()) {
            answers.append(answer.no()).append(". 질문: ").append(answer.question()).append('\n')
                    .append("   대답: ").append(answer.transcript()).append('\n');
        }

        String response = llm.generateText(LlmPurpose.SUMMARY, prompt.replace("{answers}", answers.toString().strip()));
        LlmSummary parsed = JSON.readValue(response, LlmSummary.class);

        jdbc.update("INSERT INTO summaries (session_id, one_line, summary, created_at) VALUES (?, ?, ?, ?)",
                sessionId, parsed.oneLine(), parsed.summary(), clock.instant().atOffset(ZoneOffset.UTC));
    }

    @Override
    public Optional<Summary> getSummary(UUID sessionId) {
        return jdbc.query("SELECT one_line, summary FROM summaries WHERE session_id = ?",
                (rs, rowNum) -> new Summary(rs.getString("one_line"), rs.getString("summary")),
                sessionId).stream().findFirst();
    }

    @Override
    public Map<UUID, String> getOneLines(Collection<UUID> sessionIds) {
        if (sessionIds.isEmpty()) {
            return Map.of();
        }
        String marks = String.join(",", Collections.nCopies(sessionIds.size(), "?"));
        Map<UUID, String> oneLines = new HashMap<>();
        jdbc.query("SELECT session_id, one_line FROM summaries WHERE session_id IN (" + marks + ")",
                rs -> {
                    String oneLine = rs.getString("one_line");
                    if (oneLine != null) {
                        oneLines.put(rs.getObject("session_id", UUID.class), oneLine);
                    }
                },
                sessionIds.toArray());
        return oneLines;
    }

    private static String readResource(String path) {
        try (InputStream in = SummaryService.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("catalog file not found: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("catalog file not readable: " + path, e);
        }
    }
}
