package ru.varino.supportagent.integration.myitmo.config;

import api.myitmo.MyItmo;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Configuration
@EnableConfigurationProperties(MyItmoConfiguration.MyItmoProperties.class)
public class MyItmoConfiguration {
    @Bean
    public MyItmo myItmo(MyItmoProperties properties) {
        MyItmo myItmo = new MyItmo();
        myItmo.auth(properties.login(), properties.password());
        return myItmo;
    }

    @Validated
    @ConfigurationProperties(prefix = "itmo")
    public record MyItmoProperties(
            @NotBlank String login,
            @NotBlank String password
    ) {
    }
}
