package com.gameapi.boot.debit;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest
class DebitApiApplicationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void contextLoadsWithoutBusinessApis() {
        assertNotNull(applicationContext);
    }
}
