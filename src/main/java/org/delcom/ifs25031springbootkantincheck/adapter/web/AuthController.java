package org.delcom.ifs25031springbootkantincheck.adapter.web;

import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.framework.web.AuthContext;
import org.delcom.ifs25031springbootkantincheck.framework.web.JsonBody;
import org.delcom.ifs25031springbootkantincheck.framework.web.PublicEndpoint;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Endpoint autentikasi. Kontrak JSON identik dengan server Express.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String FIELD_USERNAME = "username";
    private static final String FIELD_EMAIL = "email";
    private static final String FIELD_PASSWORD = "password";

    private final AuthUseCase authUseCase;

    public AuthController(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;
    }

    @PublicEndpoint
    @GetMapping("/bootstrap-status")
    public AuthUseCase.BootstrapStatus bootstrapStatus() {
        return authUseCase.getBootstrapStatus();
    }

    @PublicEndpoint
    @PostMapping("/claim-admin")
    public ResponseEntity<AuthUseCase.AuthResult> claimAdmin(
            @RequestBody(required = false) JsonNode body
    ) {
        AuthUseCase.AuthResult result = authUseCase.claimInitialAdmin(
                JsonBody.text(body, "nama"),
                JsonBody.text(body, FIELD_USERNAME),
                JsonBody.text(body, FIELD_EMAIL),
                JsonBody.text(body, FIELD_PASSWORD),
                JsonBody.textOrNull(body, "passcode")
        );
        return ResponseEntity.status(201).body(result);
    }

    @PublicEndpoint
    @PostMapping("/register")
    public ResponseEntity<AuthUseCase.AuthResult> register(
            @RequestBody(required = false) JsonNode body
    ) {
        AuthUseCase.AuthResult result = authUseCase.registerAccount(
                JsonBody.text(body, "nama"),
                JsonBody.text(body, FIELD_USERNAME),
                JsonBody.text(body, FIELD_EMAIL),
                JsonBody.text(body, FIELD_PASSWORD),
                JsonBody.textOrNull(body, "passcode")
        );
        return ResponseEntity.status(201).body(result);
    }

    @PublicEndpoint
    @PostMapping("/register-student")
    public ResponseEntity<AuthUseCase.AuthResult> registerStudent(
            @RequestBody(required = false) JsonNode body
    ) {
        AuthUseCase.AuthResult result = authUseCase.registerStudent(
                JsonBody.text(body, "nama"),
                JsonBody.text(body, "nim"),
                JsonBody.text(body, "prodi"),
                JsonBody.text(body, FIELD_USERNAME),
                JsonBody.text(body, FIELD_EMAIL),
                JsonBody.text(body, FIELD_PASSWORD)
        );
        return ResponseEntity.status(201).body(result);
    }

    @PublicEndpoint
    @PostMapping("/login")
    public AuthUseCase.AuthResult login(
            @RequestBody(required = false) JsonNode body
    ) {
        return authUseCase.loginWithCredentials(
                JsonBody.text(body, "identifier"),
                JsonBody.text(body, FIELD_PASSWORD)
        );
    }

    @PublicEndpoint
    @PostMapping("/google")
    public ResponseEntity<Map<String, Object>> loginWithGoogle(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) JsonNode body
    ) {
        String token = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring("Bearer ".length()).trim()
                : "";
        if (token.isEmpty()) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("error", "Token Google/Firebase diperlukan.");
            return ResponseEntity.status(401).body(error);
        }

        // Verifikasi Firebase ID token tidak tersedia pada deployment Java ini.
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("error",
                "Login Google belum dikonfigurasi pada server ini. "
                        + "Silakan login dengan email/username dan password.");
        return ResponseEntity.status(401).body(error);
    }

    @GetMapping("/me")
    public Map<String, Object> me(HttpServletRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("user", AuthContext.require(request));
        return response;
    }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(
            HttpServletRequest request,
            @RequestBody(required = false) JsonNode body
    ) {
        var current = AuthContext.require(request);
        var updated = authUseCase.updateProfile(
                current.id(),
                JsonBody.text(body, "nama"),
                JsonBody.text(body, "prodi")
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("user", updated);
        return response;
    }

    @PutMapping("/password")
    public Map<String, Object> changePassword(
            HttpServletRequest request,
            @RequestBody(required = false) JsonNode body
    ) {
        var current = AuthContext.require(request);
        authUseCase.changePassword(
                current.id(),
                JsonBody.textOrNull(body, "currentPassword"),
                JsonBody.text(body, "newPassword")
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Password berhasil diperbarui.");
        return response;
    }
}
