package com.anbu.elder;

import com.anbu.elder.ElderDtos.CreateElderRequest;
import com.anbu.elder.ElderDtos.ElderResponse;
import com.anbu.elder.ElderDtos.ElderSummary;
import com.anbu.elder.ElderDtos.UpdateElderRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/elders")
public class ElderController {

    private final ElderService service;

    public ElderController(ElderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ElderResponse create(@Valid @RequestBody CreateElderRequest req) {
        return service.create(req);
    }

    @GetMapping
    public Map<String, List<ElderSummary>> list() {
        return Map.of("items", service.list());
    }

    @GetMapping("/{elderId}")
    public ElderResponse get(@PathVariable UUID elderId) {
        return service.get(elderId);
    }

    @PatchMapping("/{elderId}")
    public ElderResponse update(@PathVariable UUID elderId, @Valid @RequestBody UpdateElderRequest req) {
        return service.update(elderId, req);
    }
}
