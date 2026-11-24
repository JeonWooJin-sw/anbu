package com.anbu.account.auth;

import com.anbu.common.ApiException;
import com.anbu.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 지금 요청한 보호자 (`Authorization: Bearer {accessToken}`, 03 §1.1).
 *
 * <p>헤더가 있으면 토큰을 확인하고, 틀리거나 만료됐으면 401.
 * 헤더가 없으면 401인데, local 프로필에서 테스트 보호자를 켜 두면 그 보호자로 처리한다(로그인 없이 화면 개발용).
 */
@Component
public class CurrentGuardian implements ApplicationRunner {

    private static final String BEARER = "Bearer ";

    private final boolean testGuardianEnabled;
    private final UUID testGuardianId;
    private final AuthService auth;
    private final GuardianRepository guardians;
    private final Clock clock;

    CurrentGuardian(
            @Value("${anbu.dev.test-guardian.enabled}") boolean testGuardianEnabled,
            @Value("${anbu.dev.test-guardian.id}") UUID testGuardianId,
            AuthService auth,
            GuardianRepository guardians,
            Clock clock) {
        this.testGuardianEnabled = testGuardianEnabled;
        this.testGuardianId = testGuardianId;
        this.auth = auth;
        this.guardians = guardians;
        this.clock = clock;
    }

    public UUID id() {
        String header = currentRequest().getHeader("Authorization");
        if (header == null) {
            if (testGuardianEnabled) return testGuardianId;
            throw unauthorized();
        }
        if (!header.startsWith(BEARER) || header.length() == BEARER.length()) {
            throw unauthorized();
        }
        return auth.guardianOf(header.substring(BEARER.length())).orElseThrow(CurrentGuardian::unauthorized);
    }

    private static HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a) {
            return a.getRequest();
        }
        throw new IllegalStateException("CurrentGuardian is only available during an HTTP request");
    }

    private static ApiException unauthorized() {
        return new ApiException(ErrorCode.UNAUTHORIZED, "authentication required");
    }

    /** 테스트 보호자가 켜져 있으면 기동할 때 DB에 한 번 만들어 둔다. */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (testGuardianEnabled && !guardians.existsById(testGuardianId)) {
            guardians.save(new Guardian(testGuardianId, "test-guardian@anbu.local", "테스트 보호자", clock.instant()));
        }
    }
}
