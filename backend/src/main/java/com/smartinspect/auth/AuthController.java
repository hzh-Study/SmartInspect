package com.smartinspect.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final SecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

    AuthController(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping("/csrf")
    CsrfToken csrfToken(CsrfToken token) { return token; }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest input, HttpServletRequest request,
            HttpServletResponse response) {
        AppUser user = users.findByEmployeeNo(input.employeeNo())
                .filter(AppUser::isEnabled)
                .filter(candidate -> encoder.matches(input.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "工号或密码错误"));
        if ("ADMIN".equals(input.channel()) && !user.hasRole(Role.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员可登录管理后台");
        }
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                user.getEmployeeNo(), null, user.getRoles().stream().map(role -> new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + role.name())).toList());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        request.getSession(true);
        request.changeSessionId();
        contexts.saveContext(context, request, response);
        return new LoginResponse(user.getEmployeeNo(), user.getName(), user.getRoles().stream().map(Enum::name).sorted().toList(), user.isMustChangePassword());
    }

    @PostMapping("/password")
    void changePassword(@Valid @RequestBody ChangePasswordRequest input, Authentication authentication) {
        AppUser user = users.findByEmployeeNo(authentication.getName()).orElseThrow();
        if (!encoder.matches(input.currentPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前密码不正确");
        }
        user.changePassword(encoder.encode(input.newPassword()));
        users.save(user);
    }

    @GetMapping("/me")
    LoginResponse me(Authentication authentication) {
        AppUser user = users.findByEmployeeNo(authentication.getName()).orElseThrow();
        if (!user.isEnabled()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return new LoginResponse(user.getEmployeeNo(), user.getName(), user.getRoles().stream().map(Enum::name).sorted().toList(), user.isMustChangePassword());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
    }

    record LoginRequest(@NotBlank String employeeNo, @NotBlank String password, String channel) {}
    record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min = 12, max = 128) String newPassword) {}
    record LoginResponse(String employeeNo, String name, java.util.List<String> roles, boolean mustChangePassword) {}
}






