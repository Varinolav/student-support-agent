package ru.varino.supportagent;

import api.myitmo.MyItmo;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class MyItmoTestConfiguration {

    @Bean
    @Primary
    public MyItmo myItmoMock() {
        return Mockito.mock(MyItmo.class);
    }
}