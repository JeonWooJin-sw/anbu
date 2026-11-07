package com.anbu.elder;

import com.anbu.common.ApiException;
import com.anbu.guardian.CurrentGuardian;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** 모든 /elders/{id} 요청은 여기서 소유권을 확인한다. 남의 어르신은 404 (v4 4.1). */
@Component
public class ElderAccess {

    private final ElderRepository elders;
    private final CurrentGuardian currentGuardian;

    public ElderAccess(ElderRepository elders, CurrentGuardian currentGuardian) {
        this.elders = elders;
        this.currentGuardian = currentGuardian;
    }

    public Elder owned(UUID elderId) {
        return elders.findOwned(elderId, currentGuardian.id()).orElseThrow(() -> ApiException.notFound("어르신"));
    }

    public Elder ownedForUpdate(UUID elderId) {
        return elders.findOwnedForUpdate(elderId, currentGuardian.id()).orElseThrow(() -> ApiException.notFound("어르신"));
    }
}
