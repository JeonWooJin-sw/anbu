package com.anbu;

import static org.assertj.core.api.Assertions.assertThat;

import com.anbu.guardian.GuardianRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** 실제 PostgreSQL에서 앱이 뜨고, Flyway 테이블과 엔티티가 맞고, 테스트 보호자가 만들어지는지 확인한다. */
@SpringBootTest(properties = "anbu.dev.test-guardian.enabled=true")
@Import(TestcontainersConfiguration.class)
class AnbuApplicationTests {

    @Autowired GuardianRepository guardians;

    @Test
    void 기동하면_테스트_보호자가_만들어진다() {
        assertThat(guardians.existsById(UUID.fromString("00000000-0000-0000-0000-000000000001"))).isTrue();
    }
}
