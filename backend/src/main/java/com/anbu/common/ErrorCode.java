package com.anbu.common;

import org.springframework.http.HttpStatus;

/** 03-spec §1.2의 오류 코드. 앱은 이 값만 보고 동작과 문구를 정하므로 명세에 있는 값만 둔다. */
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    LINK_CODE_INVALID(HttpStatus.NOT_FOUND),
    SESSION_ENDED(HttpStatus.CONFLICT),
    ALREADY_POSTPONED(HttpStatus.CONFLICT),
    TOO_MANY_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS),
    TRY_AGAIN(HttpStatus.SERVICE_UNAVAILABLE);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
