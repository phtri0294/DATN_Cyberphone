package cyberphone.com.config;

import cyberphone.com.account.service.LocalAdminBootstrapService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Disabled by default; explicit opt-in only for fresh local DEV instances. */
@Configuration
public class DevAdminBootstrapConfiguration {
    @Bean
    @ConditionalOnProperty(name="cyberphone.dev.bootstrap-admin",havingValue="true")
    public ApplicationRunner bootstrapLocalAdmin(
        LocalAdminBootstrapService bootstrap,
        @Value("${spring.datasource.url}")String jdbcUrl,
        @Value("${cyberphone.dev.admin-username:}")String username,
        @Value("${cyberphone.dev.admin-email:}")String email,
        @Value("${cyberphone.dev.admin-password:}")String password) {
        if(!jdbcUrl.matches("(?i)^jdbc:sqlserver://(?:localhost|127\\.0\\.0\\.1):[0-9]+;.*databaseName=Cyberphone_DATN_CODE0083(?:;.*)?$"))
            throw new IllegalStateException("Bootstrap only allowed for the local Cyberphone_DATN_CODE0083 DEV database");
        if(username.isBlank()||email.isBlank()||password.length()<12)
            throw new IllegalStateException("Explicit DEV admin username, email, password >=12 required");
        return args -> bootstrap.bootstrap(username,email,password);
    }
}
