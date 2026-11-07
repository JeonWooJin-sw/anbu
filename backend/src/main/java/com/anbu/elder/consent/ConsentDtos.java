package com.anbu.elder.consent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class ConsentDtos {

    private ConsentDtos() {}

    public record RecordConsentRequest(@NotNull ConsentType type, @NotBlank @Size(max = 20) String documentVersion) {}

    public record ConsentView(ConsentType type, String documentVersion, Instant recordedAt) {}
}
