package istad.ha.iamservice.infrastructure.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import istad.ha.iamservice.infrastructure.properties.ClientSeedProperties;
import istad.ha.iamservice.infrastructure.properties.TokenAudienceProperties;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ClientSeedProperties.class, TokenAudienceProperties.class})
public class IamPropertiesConfig {
}
