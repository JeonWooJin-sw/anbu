package com.anbu.common;

import java.util.Map;

/** 03-spec §1.2의 오류 응답을 코드로 던지기 위한 예외. */
public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final Map<String, Object> details;

    public ApiException(ErrorCode code, String message, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.details = details;
    }

    public ApiException(ErrorCode code, String message) {
        this(code, message, Map.of());
    }

    public ErrorCode code() { return code; }
    public Map<String, Object> details() { return details; }
}
