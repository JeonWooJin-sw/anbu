package com.anbu.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** 명세에 있는 오류를 03-spec §1.2 형식 {error:{code,message,requestId,details}}로 응답한다. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Map<String, Object>> handle(ApiException e) {
        return body(e.code(), e.getMessage(), e.details());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> handle(MethodArgumentNotValidException e) {
        Map<String, Object> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return body(ErrorCode.VALIDATION_FAILED, "invalid request", Map.of("fields", fields));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> handle(HttpMessageNotReadableException e) {
        return body(ErrorCode.VALIDATION_FAILED, "unreadable request body", Map.of());
    }

    /** 경로·쿼리 값의 형식이 틀림 (예: UUID가 아닌 elderId). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Map<String, Object>> handle(MethodArgumentTypeMismatchException e) {
        return body(ErrorCode.VALIDATION_FAILED, "invalid parameter",
                Map.of("fields", Map.of(e.getName(), "invalid format")));
    }

    /** 필수 쿼리 값이 없음 (예: checks?date=). */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<Map<String, Object>> handle(MissingServletRequestParameterException e) {
        return body(ErrorCode.VALIDATION_FAILED, "missing parameter",
                Map.of("fields", Map.of(e.getParameterName(), "required")));
    }

    private static ResponseEntity<Map<String, Object>> body(
            ErrorCode code, String message, Map<String, Object> details) {
        String requestId = UUID.randomUUID().toString();
        // requestId로 응답과 로그를 맞춰 볼 수 있게 한다. 입력값은 남기지 않는다
        log.info("request rejected requestId={} status={} code={}", requestId, code.status().value(), code);
        return ResponseEntity.status(code.status()).body(Map.of("error", Map.of(
                "code", code.name(), "message", message,
                "requestId", requestId, "details", details)));
    }
}
