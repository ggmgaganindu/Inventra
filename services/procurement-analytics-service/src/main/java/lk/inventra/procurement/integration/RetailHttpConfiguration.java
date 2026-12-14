package lk.inventra.procurement.integration;

import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.util.Timeout;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration(proxyBeanMethods = false)
@Profile("!demo")
class RetailHttpConfiguration {
    @Bean
    @LoadBalanced
    RestTemplate discoveryRestTemplate(CloseableHttpClient client) {
        return directRestTemplate(client);
    }

    @Bean
    RestTemplate directRestTemplate(CloseableHttpClient client) {
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(client);
        factory.setConnectTimeout(3000);
        return new RestTemplate(factory);
    }

    @Bean(destroyMethod = "close")
    CloseableHttpClient retailHttpClient() {
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.ofSeconds(3))
                .setResponseTimeout(Timeout.ofSeconds(8)).build();
        return HttpClients.custom().setDefaultRequestConfig(requestConfig).disableAutomaticRetries().build();
    }
}
