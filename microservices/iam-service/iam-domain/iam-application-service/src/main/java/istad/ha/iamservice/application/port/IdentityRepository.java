package istad.ha.iamservice.application.port;

import java.util.*;

import istad.ha.iamservice.domain.model.*;

public interface IdentityRepository {
    Identity save(Identity identity);

    Optional<Identity> findByUuid(UUID uuid);

    Optional<Identity> findByProviderAndSubject(Provider provider, String subject);

    List<Identity> findByUserId(long userId);
}
