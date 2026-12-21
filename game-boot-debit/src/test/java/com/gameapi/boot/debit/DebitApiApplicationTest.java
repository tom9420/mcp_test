package com.gameapi.boot.debit;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

/** 扣款服务上下文加载验收。 */
@SpringBootTest
class DebitApiApplicationTest {

    /** applicationContext。 */
    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void contextLoadsWithoutBusinessApis() {
        assertNotNull(applicationContext);
    }
}
