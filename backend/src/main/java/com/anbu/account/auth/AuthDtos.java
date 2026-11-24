package com.anbu.account.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** 03-spec §3.2 회원가입 · 로그인. 필드 이름은 openapi.yaml과 같다. */
final class AuthDtos {

    private AuthDtos() {}

    /** 비밀번호 72자 상한은 BCrypt가 72바이트까지만 쓰기 때문. */
    record SignUpRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 40) String name) {}

    record SignUpResponse(UUID guardianId) {}

    record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    record LoginResponse(String accessToken, UUID guardianId) {}
}
