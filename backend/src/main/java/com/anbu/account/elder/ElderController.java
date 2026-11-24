package com.anbu.account.elder;

import com.anbu.account.elder.ElderDtos.ElderListResponse;
import com.anbu.account.elder.ElderDtos.ElderSettingsResponse;
import com.anbu.account.elder.ElderDtos.LinkDeviceRequest;
import com.anbu.account.elder.ElderDtos.LinkDeviceResponse;
import com.anbu.account.elder.ElderDtos.RegisterElderRequest;
import com.anbu.account.elder.ElderDtos.RegisterElderResponse;
import com.anbu.account.elder.ElderDtos.SaveSettingsRequest;
import com.anbu.account.elder.ElderDtos.SaveSettingsResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 03-spec §3.2 API 3 · 4 · 5 · 6 · 7. 경로 앞의 /api는 context-path. */
@RestController
class ElderController {

    private final ElderService service;

    ElderController(ElderService service) {
        this.service = service;
    }

    @PostMapping("/guardian/elders")
    @ResponseStatus(HttpStatus.CREATED)
    RegisterElderResponse register(@Valid @RequestBody RegisterElderRequest req) {
        return service.register(req);
    }

    @GetMapping("/guardian/elders")
    ElderListResponse list() {
        return service.list();
    }

    @GetMapping("/guardian/elders/{elderId}/settings")
    ElderSettingsResponse getSettings(@PathVariable UUID elderId) {
        return service.getSettings(elderId);
    }

    @PutMapping("/guardian/elders/{elderId}/settings")
    SaveSettingsResponse saveSettings(@PathVariable UUID elderId, @Valid @RequestBody SaveSettingsRequest req) {
        return service.saveSettings(elderId, req);
    }

    @PostMapping("/elder/link")
    LinkDeviceResponse link(@Valid @RequestBody LinkDeviceRequest req, HttpServletRequest http) {
        return service.link(req.code(), http.getRemoteAddr());
    }
}
