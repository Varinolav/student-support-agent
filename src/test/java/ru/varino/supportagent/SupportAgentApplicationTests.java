package ru.varino.supportagent;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(MyItmoTestConfiguration.class)
class SupportAgentApplicationTests {

    @Test
    void contextLoads() {
    }

}
