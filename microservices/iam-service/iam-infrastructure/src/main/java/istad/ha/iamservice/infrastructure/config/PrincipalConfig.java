package istad.ha.iamservice.infrastructure.config;

import java.util.function.Function;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.UserDetails;

import istad.ha.iamservice.application.AuthUserResult;
import istad.ha.iamservice.infrastructure.security.IamUserPrincipal;

@Configuration(proxyBeanMethods = false)
public class PrincipalConfig {
    @Bean
    public Function<AuthUserResult, UserDetails> federatedUserDetailsFactory() {
        return IamUserPrincipal::fromFederated;
    }
}
