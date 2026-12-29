package com.employeehrm.controller;

import com.employeehrm.dto.LoginDto;
import com.employeehrm.dto.NewLoginDto;
import com.employeehrm.dto.TemporaryLoginDto;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.LoginService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** HR giving employees a login, and taking it away. */
@RestController
@RequestMapping("/api/employees/{employeeId}/login")
class LoginController {
    private final LoginService logins;

    LoginController(LoginService logins) {
        this.logins = logins;
    }

    @GetMapping
    LoginDto find(@PathVariable Long employeeId, @AuthenticationPrincipal SignedIn signedIn) {
        return logins.find(employeeId, signedIn);
    }

    @PostMapping
    TemporaryLoginDto create(@PathVariable Long employeeId, @Valid @RequestBody NewLoginDto data, @AuthenticationPrincipal SignedIn signedIn) {
        return logins.create(employeeId, data, signedIn);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable Long employeeId, @AuthenticationPrincipal SignedIn signedIn) {
        logins.remove(employeeId, signedIn);
    }
}
