package istad.ha.iamservice.restapi.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import istad.ha.iamservice.application.port.IamPlatformPort;
import istad.ha.iamservice.application.result.IamPlatformModels.PasswordResetRequestResult;
import istad.ha.iamservice.restapi.dto.Requests;

@RestController
@RequestMapping("/api/auth/password-reset")
@RequiredArgsConstructor
public class PasswordResetController {
    private final IamPlatformPort platform;

    public record ResetRequest(@NotBlank @Size(max = 255) String identifier) implements Requests.Strict {
    }

    public record ResetConfirm(@NotBlank @Size(max = 255) String token,
                               @NotBlank @Size(min = 8, max = 72) String newPassword,
                               @NotBlank String confirmPassword) implements Requests.Strict {
        @Override
        public String toString() {
            return "ResetConfirm[redacted]";
        }
    }

    @PostMapping("/request")
    public PasswordResetRequestResult request(@Valid @RequestBody ResetRequest body) {
        return platform.requestPasswordReset(body.identifier());
    }

    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@Valid @RequestBody ResetConfirm body) {
        platform.confirmPasswordReset(body.token(), body.newPassword(), body.confirmPassword());
    }
}
