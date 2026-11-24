package com.anbu.account.elder;

import com.anbu.common.contract.Disease;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** 03-spec §3.2 요청·응답. 필드 이름은 packages/contracts/openapi.yaml과 같다. */
final class ElderDtos {

    static final String PHONE = "^[0-9-]{9,20}$";
    static final String CALL_TIME = "^([01][0-9]|2[0-3]):[0-5][0-9]$";
    static final String LINK_CODE = "^[0-9]{6}$";

    private ElderDtos() {}

    record RegisterElderRequest(
            @NotBlank @Size(max = 40) String name,
            @NotNull @Pattern(regexp = PHONE) String guardianPhone,
            @NotEmpty List<@NotNull Disease> diseases,
            @AssertTrue(message = "consent required") boolean consent) {}

    record RegisterElderResponse(UUID elderId, String linkCode) {}

    record ElderSummary(UUID elderId, String name, boolean linked, String callTime,
                        SessionStatus todayStatus, SessionResult todayResult, String todayOneLine) {}

    record ElderListResponse(List<ElderSummary> elders) {}

    record ElderSettingsResponse(
            UUID elderId, String name, String guardianPhone, List<Disease> diseases,
            List<String> medications, String callTime, List<String> customQuestions,
            int totalQuestions, boolean linked, String linkCode) {}

    /** guardianPhone · diseases · medications는 보내지 않으면(null) 그대로 둔다. */
    record SaveSettingsRequest(
            @NotNull @Pattern(regexp = CALL_TIME) String callTime,
            @Pattern(regexp = PHONE) String guardianPhone,
            @Size(min = 1) List<@NotNull Disease> diseases,
            @Size(max = 10) List<@NotBlank @Size(max = 40) String> medications,
            @NotNull @Size(max = 5) List<@NotBlank @Size(max = 100) String> customQuestions) {}

    record SaveSettingsResponse(String callTime, int totalQuestions) {}

    record LinkDeviceRequest(@NotNull @Pattern(regexp = LINK_CODE) String code) {}

    record LinkDeviceResponse(String deviceToken, String guardianPhone, UUID elderId) {}
}
