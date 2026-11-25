package com.anbu.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

/** 오류 코드와 HTTP 상태, 응답 형식이 03-spec §1.2와 같은지 확인한다. */
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void 오류_코드는_명세의_HTTP_상태와_같다() {
        assertThat(ErrorCode.values()).hasSize(7);
        assertThat(ErrorCode.VALIDATION_FAILED.status().value()).isEqualTo(400);
        assertThat(ErrorCode.UNAUTHORIZED.status().value()).isEqualTo(401);
        assertThat(ErrorCode.LINK_CODE_INVALID.status().value()).isEqualTo(404);
        assertThat(ErrorCode.SESSION_ENDED.status().value()).isEqualTo(409);
        assertThat(ErrorCode.ALREADY_POSTPONED.status().value()).isEqualTo(409);
        assertThat(ErrorCode.TOO_MANY_ATTEMPTS.status().value()).isEqualTo(429);
        assertThat(ErrorCode.TRY_AGAIN.status().value()).isEqualTo(503);
    }

    @Test
    @SuppressWarnings("unchecked")
    void 오류_응답은_명세의_형식을_따른다() {
        ResponseEntity<Map<String, Object>> response =
                handler.handle(new ApiException(ErrorCode.SESSION_ENDED, "session already ended"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        Map<String, Object> error = (Map<String, Object>) response.getBody().get("error");
        assertThat(error).containsOnlyKeys("code", "message", "requestId", "details");
        assertThat(error).containsEntry("code", "SESSION_ENDED");
        assertThat(error).containsEntry("message", "session already ended");
        assertThat(error.get("requestId")).asString().isNotBlank();
    }
}
