package com.gameapi.user.config;

import com.gameapi.shard.config.UserDataSourceProperties;
import com.gameapi.user.bank.mapper.UserBankCardMapper;
import com.gameapi.user.bank.mapper.UserBankCardReplaceMapper;
import com.gameapi.user.constant.BankCardLimits;
import com.gameapi.user.service.BankCardCipher;
import com.gameapi.user.service.BankCardService;
import com.gameapi.user.service.BankCardStore;
import com.gameapi.user.service.PlusBankCardStore;
import com.gameapi.user.service.SnowflakeIdGenerator;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** 装配银行卡加密、存储与用户侧服务。 */
@Configuration
public class BankCardModuleConfiguration {

    /**
     * 提供银行卡字段加密器。密钥缺失或长度不对时启动失败。
     *
     * @param aesKey Base64 编码的 32 字节密钥
     * @return 加密器
     */
    @Bean
    public BankCardCipher bankCardCipher(@Value("${game.bank-card.aes-key:}") String aesKey) {
        if (aesKey == null || aesKey.isBlank()) {
            throw new IllegalStateException("game.bank-card.aes-key is required");
        }
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(aesKey.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("game.bank-card.aes-key must be Base64", ex);
        }
        if (keyBytes.length != BankCardLimits.AES_KEY_LENGTH) {
            throw new IllegalStateException("game.bank-card.aes-key must decode to 32 bytes");
        }
        return new BankCardCipher(keyBytes);
    }

    /**
     * 在用户库数据源存在时创建 JDBC 绑卡存储。
     *
     * @param cardMapper 银行卡 Mapper
     * @param replaceMapper 更换申请 Mapper
     * @param userTransactionTemplate 用户库事务模板
     * @return 绑卡存储
     */
    @Bean
    @ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = "jdbc-url")
    public BankCardStore bankCardStore(
            UserBankCardMapper cardMapper,
            UserBankCardReplaceMapper replaceMapper,
            @Qualifier(UserModuleConfiguration.USER_TX) TransactionTemplate userTransactionTemplate) {
        return new PlusBankCardStore(cardMapper, replaceMapper, userTransactionTemplate);
    }

    /**
     * 提供用户侧绑卡服务。
     *
     * @param bankCardStore 绑卡存储
     * @param bankCardCipher 字段加密器
     * @param snowflakeIdGenerator ID 生成器
     * @return 绑卡服务
     */
    @Bean
    @ConditionalOnBean(BankCardStore.class)
    public BankCardService bankCardService(
            BankCardStore bankCardStore, BankCardCipher bankCardCipher, SnowflakeIdGenerator snowflakeIdGenerator) {
        return new BankCardService(bankCardStore, bankCardCipher, snowflakeIdGenerator);
    }
}
