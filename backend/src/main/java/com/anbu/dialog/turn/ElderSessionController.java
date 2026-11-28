package com.anbu.dialog.turn;

import com.anbu.account.api.AccountApi;
import com.anbu.common.ApiException;
import com.anbu.common.ErrorCode;
import com.anbu.dialog.turn.ElderSessionDtos.CurrentSessionResponse;
import com.anbu.dialog.turn.ElderSessionDtos.EndSessionRequest;
import com.anbu.dialog.turn.ElderSessionDtos.EndSessionResponse;
import com.anbu.dialog.turn.ElderSessionDtos.StartSessionResponse;
import com.anbu.dialog.turn.ElderSessionDtos.SubmitAnswerResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 03-spec §5.2 API 11~14 고령자 음성 대화. 경로 앞의 /api는 context-path. */
@RestController
class ElderSessionController {

    private static final String BEARER = "Bearer ";

    private final AccountApi account;
    private final ElderSessionService service;

    ElderSessionController(AccountApi account, ElderSessionService service) {
        this.account = account;
        this.service = service;
    }

    @GetMapping("/elder/sessions/current")
    CurrentSessionResponse current(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return service.getCurrentSession(resolveElder(authorization));
    }

    @PostMapping("/elder/sessions/{sessionId}/start")
    StartSessionResponse start(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable UUID sessionId) {
        return service.startSession(resolveElder(authorization), sessionId);
    }

    @PostMapping(value = "/elder/sessions/{sessionId}/answers", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    SubmitAnswerResponse submitAnswer(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable UUID sessionId,
            @RequestParam(required = false) Integer questionNo,
            @RequestParam(required = false) Integer attempt,
            @RequestPart(value = "audio", required = false) MultipartFile audio,
            @RequestParam(defaultValue = "false") boolean noSpeech) {
        UUID elderId = resolveElder(authorization);
        Map<String, Object> fields = new LinkedHashMap<>();
        if (questionNo == null || questionNo < 1) {
            fields.put("questionNo", "must be at least 1");
        }
        if (attempt == null || (attempt != 1 && attempt != 2)) {
            fields.put("attempt", "must be 1 or 2");
        }
        if (audio == null || audio.isEmpty()) {
            fields.put("audio", "must not be empty");
        }
        if (!fields.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "invalid answer submission",
                    Map.of("fields", fields));
        }

        byte[] audioBytes;
        try {
            audioBytes = audio.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return service.submitAnswer(elderId, sessionId, questionNo, attempt, audioBytes, audio.getContentType(),
                noSpeech);
    }

    @PostMapping("/elder/sessions/{sessionId}/end")
    EndSessionResponse end(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable UUID sessionId,
            @Valid @RequestBody EndSessionRequest request) {
        return service.endSession(resolveElder(authorization), sessionId, request.closedByUser());
    }

    private UUID resolveElder(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER)) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "authentication required");
        }
        String token = authorization.substring(BEARER.length());
        if (token.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "authentication required");
        }
        return account.resolveElder(token);
    }
}
