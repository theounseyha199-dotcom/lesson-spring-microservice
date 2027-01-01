package istad.ha.iamservice.bootstrap;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import istad.ha.iamservice.application.port.AssignmentRepository;
import istad.ha.iamservice.application.port.PermissionRepository;
import istad.ha.iamservice.application.port.RoleRepository;
import istad.ha.iamservice.application.port.UserRepository;
import istad.ha.iamservice.config.BootstrapProperties;
import istad.ha.iamservice.domain.model.RolePermission;
import istad.ha.iamservice.domain.model.SystemDefaults;
import istad.ha.iamservice.domain.model.User;
import istad.ha.iamservice.domain.model.UserProfile;
import istad.ha.iamservice.domain.model.UserRole;

@Component
@RequiredArgsConstructor
public class InitCore implements ApplicationRunner {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final AssignmentRepository assignments;
    private final PasswordEncoder encoder;
    private final BootstrapProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Instant now = clock.instant();
        String actor = properties.actor();
        for (var definition : SystemDefaults.permissions(actor, now)) {
            if (permissions.findByName(definition.name()).isEmpty()) permissions.save(definition);
        }
        for (var definition : SystemDefaults.roles(actor, now)) {
            var role = roles.findByName(definition.name()).orElseGet(() -> roles.save(definition));
            if (!role.assignable()) continue;
            var existing = assignments.findRolePermissions(Set.of(role.id()));
            for (var name : SystemDefaults.permissionNamesFor(role.name())) {
                var permission = permissions.findByName(name).orElseThrow();
                if (permission.assignable() && existing.stream().noneMatch(a -> a.permissionId() == permission.id())) {
                    assignments.save(RolePermission.assign(role, permission, actor, now, null, "System default"));
                }
            }
        }
        for (var seed : properties.users()) seedUser(seed, actor, now);
    }

    private void seedUser(BootstrapProperties.UserSeed seed, String actor, Instant now) {
        if (users.usernameExists(seed.username())) return;
        var profile = UserProfile.basic(seed.givenName(), seed.familyName(), "en");
        var user = users.save(User.create(seed.username(), seed.email(), encoder.encode(seed.password()), profile, actor, now));
        for (var name : seed.roles()) {
            var role = roles.findByName(name).orElseThrow(() -> new IllegalStateException("Unknown configured bootstrap role: " + name));
            assignments.save(UserRole.assign(user, role, actor, now, null, "Initial user role"));
        }
    }
}
