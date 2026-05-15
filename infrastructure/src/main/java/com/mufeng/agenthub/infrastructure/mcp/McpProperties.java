package com.mufeng.agenthub.infrastructure.mcp;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@ConfigurationProperties(prefix = "agenthub.mcp")
public class McpProperties {

    private boolean enabled = true;

    private String endpoint = "/mcp";

    private long requestTimeoutSeconds = 20L;

    private String clientName = "agent-hub-service";

    private String clientVersion = "1.0.0";

    private Map<String, Server> servers = new HashMap<>();

    private Map<String, Agent> agents = new HashMap<>();

    public ResolvedServer resolve(String serverName, Server server) {
        return new ResolvedServer(
                serverName,
                server.isEnabled(),
                server.getBaseUrl(),
                defaultIfBlank(server.getEndpoint(), endpoint),
                server.getRequestTimeoutSeconds() == null ? requestTimeoutSeconds : server.getRequestTimeoutSeconds(),
                defaultIfBlank(server.getClientName(), clientName),
                defaultIfBlank(server.getClientVersion(), clientVersion),
                server.getAuthorization()
        );
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    @Data
    public static class Server {

        private boolean enabled = true;

        private String baseUrl;

        private String endpoint;

        private Long requestTimeoutSeconds;

        private String clientName;

        private String clientVersion;

        private String authorization;
    }

    public record ResolvedServer(
            String name,
            boolean enabled,
            String baseUrl,
            String endpoint,
            long requestTimeoutSeconds,
            String clientName,
            String clientVersion,
            String authorization) {
    }

    @Data
    public static class Agent {

        private boolean enabled = true;

        private List<String> servers = new ArrayList<>();

        private List<String> tools = new ArrayList<>();

        private List<String> excludeTools = new ArrayList<>();
    }
}
