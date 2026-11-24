package com.anbu.account.auth;

import com.anbu.account.auth.AuthDtos.LoginRequest;
import com.anbu.account.auth.AuthDtos.LoginResponse;
import com.anbu.account.auth.AuthDtos.SignUpRequest;
import com.anbu.account.auth.AuthDtos.SignUpResponse;
import com.anbu.common.ApiException;
import com.anbu.common.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 보호자 가입 · 로그인 · 토큰 확인 (03 §3.2, §1.1). */
@Service
class AuthService {

    private final GuardianRepository guardians;
    private final GuardianTokenRepository tokens;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Clock clock;
    private final Duration tokenTtl;
    /** 없는 이메일로 로그인해도 비교 시간이 같도록 쓰는 해시. 이메일 존재 여부를 응답 시간으로 드러내지 않는다. */
    private final String dummyHash;

    AuthService(GuardianRepository guardians, GuardianTokenRepository tokens, Clock clock,
                @Value("${anbu.auth.token-ttl}") Duration tokenTtl) {
        this.guardians = guardians;
        this.tokens = tokens;
        this.clock = clock;
        this.tokenTtl = tokenTtl;
        this.dummyHash = encoder.encode("dummy-password-for-timing");
    }

    @Transactional
    SignUpResponse signUp(SignUpRequest req) {
        String email = normalize(req.email());
        if (guardians.existsByLoginEmail(email)) {
            throw duplicateEmail();
        }
        Guardian g = Guardian.signUp(UUID.randomUUID(), email, encoder.encode(req.password()),
                req.name().strip(), clock.instant());
        try {
            guardians.saveAndFlush(g);
        } catch (DataIntegrityViolationException e) {
            throw duplicateEmail();   // 같은 이메일로 동시에 가입한 경우
        }
        return new SignUpResponse(g.getId());
    }

    /** 이메일이 없든 비밀번호가 틀리든 같은 401을 준다. */
    @Transactional
    LoginResponse login(LoginRequest req) {
        Optional<Guardian> found = guardians.findByLoginEmail(normalize(req.email()));
        String hash = found.map(Guardian::getPasswordHash).orElse(dummyHash);
        boolean ok = hash != null && encoder.matches(req.password(), hash);
        if (found.isEmpty() || !ok) {
            throw unauthorized();
        }
        Instant now = clock.instant();
        String token = Tokens.newToken();
        tokens.save(new GuardianToken(Tokens.hash(token), found.get().getId(), now.plus(tokenTtl), now));
        return new LoginResponse(token, found.get().getId());
    }

    /** 유효한 토큰이면 보호자 ID. 만료됐거나 없으면 비어 있다. */
    @Transactional(readOnly = true)
    Optional<UUID> guardianOf(String accessToken) {
        return tokens.findByTokenHashAndExpiresAtAfter(Tokens.hash(accessToken), clock.instant())
                .map(GuardianToken::getGuardianId);
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** 이메일 중복은 오류 코드가 정해지지 않아(Q-22) 입력값 오류로 칸에 표시한다. */
    private static ApiException duplicateEmail() {
        return new ApiException(ErrorCode.VALIDATION_FAILED, "email already registered",
                Map.of("fields", Map.of("email", "already registered")));
    }

    private static ApiException unauthorized() {
        return new ApiException(ErrorCode.UNAUTHORIZED, "authentication required");
    }
}
