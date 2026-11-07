package com.anbu.guardian;

import com.anbu.common.ApiException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 지금 요청한 보호자가 누구인지 알려 준다.
 *
 * <p>로그인(G04)이 생기기 전까지는 설정의 테스트 보호자로 동작한다(local 프로필만).
 * G04에서는 이 클래스 안쪽만 Spring Security 세션의 principal로 바꾸면 되고,
 * 호출하는 쪽(소유권 검사)은 그대로 둔다.
 */
@Component
public class CurrentGuardian implements ApplicationRunner {

    private final boolean testGuardianEnabled;
    private final UUID testGuardianId;
    private final GuardianRepository guardians;
    private final Clock clock;

    public CurrentGuardian(
            @Value("${anbu.dev.test-guardian.enabled}") boolean testGuardianEnabled,
            @Value("${anbu.dev.test-guardian.id}") UUID testGuardianId,
            GuardianRepository guardians,
            Clock clock) {
        this.testGuardianEnabled = testGuardianEnabled;
        this.testGuardianId = testGuardianId;
        this.guardians = guardians;
        this.clock = clock;
    }

    public UUID id() {
        if (testGuardianEnabled) {
            return testGuardianId;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "로그인이 필요합니다.");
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
