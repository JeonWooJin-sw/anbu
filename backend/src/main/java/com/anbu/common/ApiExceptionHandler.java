package com.anbu.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 오류 응답을 v4 4.1 형식 {error:{code,message,requestId,details}}로 통일한다. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Map<String, Object>> handle(ApiException e) {
        return body(e.status(), e.code(), e.getMessage(), e.details());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> handle(MethodArgumentNotValidException e) {
        Map<String, Object> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return body(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "입력값을 확인하세요.", Map.of("fields", fields));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> handle(HttpMessageNotReadableException e) {
        return body(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "요청 본문을 읽을 수 없습니다.", Map.of());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<Map<String, Object>> handle(OptimisticLockingFailureException e) {
        return handle(ApiException.versionConflict());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> handle(Exception e) {
        if (e instanceof ErrorResponse er) {
            // 없는 경로 404, 지원하지 않는 Content-Type 415, 메서드 405 등은 원래 상태 코드를 그대로 쓴다
            HttpStatus status = HttpStatus.valueOf(er.getStatusCode().value());
            return body(status, "REQUEST_REJECTED", status.getReasonPhrase(), Map.of());
        }
        String requestId = UUID.randomUUID().toString();
        // 요청 본문(개인정보)은 남기지 않고 예외 종류만 남긴다
        log.error("unhandled error requestId={} type={}", requestId, e.getClass().getName(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", Map.of(
                "code", "INTERNAL_ERROR", "message", "서버 오류가 발생했습니다.",
                "requestId", requestId, "details", Map.of())));
    }

    private static ResponseEntity<Map<String, Object>> body(
            HttpStatus status, String code, String message, Map<String, Object> details) {
        return ResponseEntity.status(status).body(Map.of("error", Map.of(
                "code", code, "message", message,
                "requestId", UUID.randomUUID().toString(), "details", details)));
    }
}
