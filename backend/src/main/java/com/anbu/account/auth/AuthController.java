package com.anbu.account.auth;

import com.anbu.account.auth.AuthDtos.LoginRequest;
import com.anbu.account.auth.AuthDtos.LoginResponse;
import com.anbu.account.auth.AuthDtos.SignUpRequest;
import com.anbu.account.auth.AuthDtos.SignUpResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 03-spec §3.2 API 1 · 2. 인증 없이 부른다. */
@RestController
class AuthController {

    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/guardian/signup")
    @ResponseStatus(HttpStatus.CREATED)
    SignUpResponse signUp(@Valid @RequestBody SignUpRequest req) {
        return auth.signUp(req);
    }

    @PostMapping("/guardian/login")
    LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }
}
