package com.colectiva.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.springframework.boot.test.context.SpringBootTest;

@Disabled("Application startup can synchronize tides into configured databases; requires isolated test infrastructure")
@SpringBootTest
class ApiApplicationTests {

    @Test
    void contextLoads() {
    }

}
