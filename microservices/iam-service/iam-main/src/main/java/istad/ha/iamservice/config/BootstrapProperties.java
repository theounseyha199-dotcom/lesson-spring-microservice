package istad.ha.iamservice.config;

import java.util.List;
import java.util.Set;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties("app.iam.bootstrap")
@Validated
public record BootstrapProperties(@NotBlank String actor, @NotEmpty List<@Valid UserSeed> users) {
    public BootstrapProperties {
        users = users == null ? List.of() : List.copyOf(users);
    }

    @Override
    public String toString() {
        return "BootstrapProperties[redacted]";
    }

    public record UserSeed(@NotBlank String username, @NotBlank @Email String email,
                           @NotBlank String password, @NotBlank String givenName, @NotBlank String familyName,
                           @NotEmpty Set<@NotBlank String> roles) {
        public UserSeed {
            roles = roles == null ? Set.of() : Set.copyOf(roles);
        }

        @Override
        public String toString() {
            return "UserSeed[redacted]";
        }
    }
}
