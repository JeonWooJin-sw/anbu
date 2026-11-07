package com.anbu.elder.consent;

import com.anbu.elder.ElderAccess;
import com.anbu.elder.consent.ConsentDtos.ConsentView;
import com.anbu.elder.consent.ConsentDtos.RecordConsentRequest;
import com.anbu.guardian.CurrentGuardian;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 보호자 동의 · 고지 기록. 같은 종류를 다시 기록하면 이전 기록은 철회 처리하고 새로 남긴다. */
@Service
public class ConsentService {

    private final ConsentRepository consents;
    private final ElderAccess access;
    private final CurrentGuardian currentGuardian;
    private final Clock clock;

    public ConsentService(ConsentRepository consents, ElderAccess access,
                          CurrentGuardian currentGuardian, Clock clock) {
        this.consents = consents;
        this.access = access;
        this.currentGuardian = currentGuardian;
        this.clock = clock;
    }

    @Transactional
    public void record(UUID elderId, RecordConsentRequest req) {
        access.owned(elderId);
        Instant now = clock.instant();
        consents.findByElderIdAndTypeAndRevokedAtIsNull(elderId, req.type()).forEach(c -> c.revoke(now));
        consents.save(Consent.byGuardian(elderId, currentGuardian.id(), req.type(), req.documentVersion().strip(), now));
    }

    @Transactional
    public void revoke(UUID elderId, ConsentType type) {
        access.owned(elderId);
        Instant now = clock.instant();
        consents.findByElderIdAndTypeAndRevokedAtIsNull(elderId, type).forEach(c -> c.revoke(now));
    }

    @Transactional(readOnly = true)
    public List<ConsentView> activeFor(UUID elderId) {
        return consents.findByElderIdAndRevokedAtIsNullOrderByRecordedAt(elderId).stream()
                .map(c -> new ConsentView(c.getType(), c.getDocumentVersion(), c.getRecordedAt()))
                .toList();
    }
}
