package kh.edu.istad.platform.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class PaymentSecurity {
    @Bean
    SecurityFilterChain paymentChain(HttpSecurity http, @Value("${bakong.order-client}") String client) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/payments").access((user, context) ->
                                new AuthorizationDecision(client.equals(user.get().getName()) &&
                                        user.get().getAuthorities().stream()
                                                .anyMatch(a -> "SCOPE_payment.write".equals(a.getAuthority()))))
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults())).build();
    }
}
