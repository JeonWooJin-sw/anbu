package com.anbu.account;

import com.anbu.account.api.AccountApi;
import com.anbu.account.api.ElderCallTime;
import com.anbu.account.api.ElderSettings;
import com.anbu.account.auth.CurrentGuardian;
import com.anbu.account.auth.Tokens;
import com.anbu.account.elder.Elder;
import com.anbu.account.elder.ElderRepository;
import com.anbu.common.ApiException;
import com.anbu.common.ErrorCode;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class AccountApiImpl implements AccountApi {

    private final ElderRepository elders;
    private final CurrentGuardian currentGuardian;

    AccountApiImpl(ElderRepository elders, CurrentGuardian currentGuardian) {
        this.elders = elders;
        this.currentGuardian = currentGuardian;
    }

    @Override
    @Transactional(readOnly = true)
    public UUID resolveElder(String deviceToken) {
        if (deviceToken == null || deviceToken.isBlank()) {
            throw unauthorized();
        }
        return elders.findByDeviceTokenHash(Tokens.hash(deviceToken))
                .map(Elder::getId)
                .orElseThrow(AccountApiImpl::unauthorized);
    }

    @Override
    @Transactional(readOnly = true)
    public ElderSettings getElderSettings(UUID elderId) {
        Elder e = elders.findById(elderId).orElseThrow(() -> new NoSuchElementException("elder " + elderId));
        return new ElderSettings(e.getId(), e.getDiseases(), e.getMedications(), e.getCustomQuestions());
    }

    @Override
    public UUID currentGuardianId() {
        return currentGuardian.id();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isGuardianOf(UUID guardianId, UUID elderId) {
        return elders.findByIdAndGuardianId(elderId, guardianId).isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public UUID getGuardianId(UUID elderId) {
        return elders.findById(elderId).map(Elder::getGuardianId)
                .orElseThrow(() -> new NoSuchElementException("elder " + elderId));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isDeviceLinked(UUID elderId) {
        return elders.existsByIdAndDeviceTokenHashIsNotNull(elderId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ElderCallTime> getCallTimes() {
        return elders.findAllByCallTimeIsNotNull().stream()
                .map(e -> new ElderCallTime(e.getId(), e.getCallTime()))
                .toList();
    }

    private static ApiException unauthorized() {
        return new ApiException(ErrorCode.UNAUTHORIZED, "authentication required");
    }
}
