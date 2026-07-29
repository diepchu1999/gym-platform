package com.gym;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class GymPlatformApiApplicationTests {

    @Test
    void contextLoads() {
    }

}
