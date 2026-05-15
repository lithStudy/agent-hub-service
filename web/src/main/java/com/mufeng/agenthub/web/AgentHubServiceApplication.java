package com.mufeng.agenthub.web;

import com.mufeng.agenthub.infrastructure.domain.Result;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * agent-hub-service启动类
 *
 * @author lith
 * @since 2025-09-15
 */
@SpringBootApplication(scanBasePackages = {"com.mufeng.agenthub.*"})
@MapperScan("com.mufeng.agenthub.biz.dal")
public class AgentHubServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AgentHubServiceApplication.class, args);
    }

    /**
     * 拨测勿删
     */
    @RestController
    public static class EchoTest {
        @GetMapping("/")
        public Result<String> echo() {
            return Result.success("agentHubApplication");
        }
    }
}