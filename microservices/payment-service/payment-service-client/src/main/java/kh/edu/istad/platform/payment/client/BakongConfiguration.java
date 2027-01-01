package kh.edu.istad.platform.payment.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class BakongConfiguration {
    @Bean
    BakongClient bakongClient(@Value("${bakong.base-url}") String url) {
        var transport = new SimpleClientHttpRequestFactory();
        transport.setConnectTimeout(3000);
        transport.setReadTimeout(35000);
        var client = RestClient.builder().baseUrl(url).requestFactory(transport).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client))
                .build().createClient(BakongClient.class);
    }
}
