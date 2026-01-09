package java.com.jira.integration;

import org.springframework.boot.Banner;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableFeignClients
@EnableJpaAuditing
public class JiraIntegrationApplication {
    public static void main(String[] args) {
        new SpringApplicationBuilder(JiraIntegrationApplication.class)
                .bannerMode(Banner.Mode.OFF)
                .run(args);
    }
}
