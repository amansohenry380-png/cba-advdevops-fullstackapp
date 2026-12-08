package com.amansohenry.blog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BlogApplicationTests {

    @Test
    void contextLoads() {
    }

    @Test
    void homeReturnsExpectedMessage() {
        assertEquals("CBA Blogging App is running", new HelloController().home());
    }
}
