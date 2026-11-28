
package com.pulsefit.eureka;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class EurekaServerApplicationTests {

    @Test
    void contextLoads() {
        assertNotNull(EurekaServerApplication.class);
    }

    @Test
    void eurekaServerApplicationClassExists() {
        assertNotNull(new EurekaServerApplication());
    }
}
