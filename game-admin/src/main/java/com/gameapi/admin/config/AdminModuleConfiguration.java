package com.gameapi.admin.config;

import com.gameapi.admin.mapper.AdminAuditLogMapper;
import com.gameapi.admin.mapper.AdminOperatorMapper;
import com.gameapi.admin.mapper.AdminOperatorRoleMapper;
import com.gameapi.admin.mapper.AdminPermissionMapper;
import com.gameapi.admin.mapper.AdminRoleMapper;
import com.gameapi.admin.mapper.AdminRolePermissionMapper;
import com.gameapi.admin.service.AdminAuditStore;
import com.gameapi.admin.service.AdminAuthService;
import com.gameapi.admin.service.AdminBootstrapSettings;
import com.gameapi.admin.service.AdminJwtService;
import com.gameapi.admin.service.AdminOperatorStore;
import com.gameapi.admin.service.AdminRoleService;
import com.gameapi.admin.service.AdminRoleStore;
import com.gameapi.admin.service.AdminUserAuditService;
import com.gameapi.admin.service.PlusAdminAuditStore;
import com.gameapi.admin.service.PlusAdminOperatorStore;
import com.gameapi.admin.service.PlusAdminRoleStore;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** 装配后台存储、JWT 与启动种子。 */
@Configuration
public class AdminModuleConfiguration {

    /** 后台库事务模板 Bean 名。 */
    static final String TX_BEAN = "adminTransactionTemplate";

    /** 后台库 JDBC URL 配置名。 */
    static final String JDBC_URL_PROPERTY = "jdbc-url";

    /**
     * 提供后台 JWT 服务。
     *
     * @param secret JWT 密钥
     * @param ttlSeconds 有效秒数
     * @return JWT 服务
     */
    @Bean
    public AdminJwtService adminJwtService(
            @Value("${game.admin.jwt-secret:}") String secret,
            @Value("${game.admin.token-ttl-seconds:7200}") long ttlSeconds) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("game.admin.jwt-secret is required");
        }
        return new AdminJwtService(secret, ttlSeconds);
    }

    /**
     * 提供部署种子账号。
     *
     * @param username 种子登录名
     * @param password 种子密码
     * @return 种子配置
     */
    @Bean
    public AdminBootstrapSettings adminBootstrapSettings(
            @Value("${game.admin.bootstrap-username:}") String username,
            @Value("${game.admin.bootstrap-password:}") String password) {
        return new AdminBootstrapSettings(username, password);
    }

    /**
     * 在后台库数据源存在时创建操作员存储。
     *
     * @param operatorMapper 操作员 Mapper
     * @param operatorRoleMapper 操作员角色 Mapper
     * @param roleMapper 角色 Mapper
     * @param adminTransactionTemplate 事务模板
     * @param snowflakeIdGenerator ID 生成器
     * @return 操作员存储
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = JDBC_URL_PROPERTY)
    public AdminOperatorStore adminOperatorStore(
            AdminOperatorMapper operatorMapper,
            AdminOperatorRoleMapper operatorRoleMapper,
            AdminRoleMapper roleMapper,
            @Qualifier(TX_BEAN) TransactionTemplate adminTransactionTemplate,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        return new PlusAdminOperatorStore(
                operatorMapper, operatorRoleMapper, roleMapper, adminTransactionTemplate, snowflakeIdGenerator);
    }

    /**
     * 在后台库数据源存在时创建角色存储。
     *
     * @param roleMapper 角色 Mapper
     * @param permissionMapper 权限 Mapper
     * @param rolePermissionMapper 角色权限 Mapper
     * @param operatorRoleMapper 操作员角色 Mapper
     * @param adminTransactionTemplate 事务模板
     * @return 角色存储
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = JDBC_URL_PROPERTY)
    public AdminRoleStore adminRoleStore(
            AdminRoleMapper roleMapper,
            AdminPermissionMapper permissionMapper,
            AdminRolePermissionMapper rolePermissionMapper,
            AdminOperatorRoleMapper operatorRoleMapper,
            @Qualifier(TX_BEAN) TransactionTemplate adminTransactionTemplate) {
        return new PlusAdminRoleStore(
                roleMapper, permissionMapper, rolePermissionMapper, operatorRoleMapper, adminTransactionTemplate);
    }

    /**
     * 在后台库数据源存在时创建审计存储。
     *
     * @param auditLogMapper 审计 Mapper
     * @param snowflakeIdGenerator ID 生成器
     * @return 审计存储
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = JDBC_URL_PROPERTY)
    public AdminAuditStore adminAuditStore(
            AdminAuditLogMapper auditLogMapper, SnowflakeIdGenerator snowflakeIdGenerator) {
        return new PlusAdminAuditStore(auditLogMapper, snowflakeIdGenerator);
    }

    /**
     * 提供后台认证服务。
     *
     * @param operatorStore 操作员存储
     * @param roleStore 角色存储
     * @param passwordHasher 密码哈希
     * @param adminJwtService JWT
     * @param bootstrapSettings 部署种子
     * @return 认证服务
     */
    @Bean
    @ConditionalOnBean({AdminOperatorStore.class, AdminRoleStore.class})
    public AdminAuthService adminAuthService(
            AdminOperatorStore operatorStore,
            AdminRoleStore roleStore,
            PasswordHasher passwordHasher,
            AdminJwtService adminJwtService,
            AdminBootstrapSettings bootstrapSettings) {
        return new AdminAuthService(operatorStore, roleStore, passwordHasher, adminJwtService, bootstrapSettings);
    }

    /**
     * 提供角色权限服务。
     *
     * @param roleStore 角色存储
     * @param auditStore 审计存储
     * @param adminAuthService 认证服务
     * @return 角色服务
     */
    @Bean
    @ConditionalOnBean({AdminAuthService.class, AdminAuditStore.class})
    public AdminRoleService adminRoleService(
            AdminRoleStore roleStore, AdminAuditStore auditStore, AdminAuthService adminAuthService) {
        return new AdminRoleService(roleStore, auditStore, adminAuthService);
    }

    /**
     * 提供后台用户权限与审计服务。
     *
     * @param adminAuthService 认证服务
     * @param auditStore 审计存储
     * @return 用户审计服务
     */
    @Bean
    @ConditionalOnBean({AdminAuthService.class, AdminAuditStore.class})
    public AdminUserAuditService adminUserAuditService(AdminAuthService adminAuthService, AdminAuditStore auditStore) {
        return new AdminUserAuditService(adminAuthService, auditStore);
    }

    /**
     * 启动时写入目录与超管种子。
     *
     * @param adminAuthService 认证服务
     * @return 启动任务
     */
    @Bean
    @ConditionalOnBean(AdminAuthService.class)
    public ApplicationRunner adminBootstrapRunner(AdminAuthService adminAuthService) {
        return args -> adminAuthService.bootstrap();
    }
}
