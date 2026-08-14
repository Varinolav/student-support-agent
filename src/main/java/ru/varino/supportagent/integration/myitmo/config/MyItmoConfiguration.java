package ru.varino.supportagent.integration.myitmo.config;

import api.myitmo.MyItmo;
import api.myitmo.MyItmoApi;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import okhttp3.OkHttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import retrofit2.Retrofit;

import java.time.Duration;

@Configuration
@Profile("!test")
@EnableConfigurationProperties(MyItmoConfiguration.MyItmoProperties.class)
public class MyItmoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public MyItmo myItmo(MyItmoProperties properties) {
        MyItmo myItmo = new MyItmo();
        OkHttpClient httpClient = myItmo.getOkHttpClient().newBuilder()
                .connectTimeout(properties.connectTimeout())
                .readTimeout(properties.readTimeout())
                .callTimeout(properties.callTimeout())
                .build();
        Retrofit retrofit = myItmo.getRetrofit().newBuilder()
                .client(httpClient)
                .build();

        myItmo.setOkHttpClient(httpClient);
        myItmo.setRetrofit(retrofit);
        myItmo.setApi(retrofit.create(MyItmoApi.class));
        myItmo.auth(properties.login(), properties.password());
        return myItmo;
    }

    @Validated
    @ConfigurationProperties(prefix = "itmo")
    public record MyItmoProperties(
            @NotBlank String login,
            @NotBlank String password,
            @NotNull Duration connectTimeout,
            @NotNull Duration readTimeout,
            @NotNull Duration callTimeout
    ) {
    }
}
