package com.mufeng.agenthub.infrastructure.mcp;

import com.alibaba.fastjson.JSON;
import com.mufeng.agenthub.infrastructure.observation.ToolCallbackObservationDecorator;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@RequiredArgsConstructor
public class McpToolRegistry {

    private static final String TOOL_NAME_SEPARATOR = "_";

    private static final String DCARE_SERVER_NAME = "dcare";

    private static final String DCARE_APP_CODE_HEADER = "dcare-app-code";

    private static final String DCARE_APP_CODE = "mcp";

    private static final int MAX_DIAGNOSTIC_BODY_LENGTH = 4000;

    private final McpProperties properties;
    private final ToolCallbackObservationDecorator toolCallbackObservationDecorator;

    private final Map<String, ServerState> serverStates = new ConcurrentHashMap<>();

    private final Map<String, List<ToolCallback>> serverCallbacks = new ConcurrentHashMap<>();

    private final List<ToolCallback> cachedCallbacks = new CopyOnWriteArrayList<>();

    private final AtomicBoolean initialized = new AtomicBoolean(false);

    public List<ToolCallback> getToolCallbacks() {
        ensureInitialized();
        return List.copyOf(cachedCallbacks);
    }

    public List<ToolCallback> getToolCallbacks(String agentName) {
        ensureInitialized();

        if (agentName == null || agentName.isBlank()) {
            log.warn("mcp agentName为空，拒绝返回MCP工具");
            return List.of();
        }

        McpProperties.Agent agent = properties.getAgents().get(agentName);
        if (agent == null) {
            log.warn("mcp agent未配置授权，拒绝返回MCP工具, agent={}", agentName);
            return List.of();
        }
        if (!agent.isEnabled()) {
            log.info("mcp agent未启用, agent={}", agentName);
            return List.of();
        }

        List<ToolCallback> callbacks = cachedCallbacks.stream()
                .filter(callback -> isAllowed(agent, callback))
                .toList();
        log.info("mcp agent工具加载完成, agent={}, toolSize={}", agentName, callbacks.size());
        return callbacks;
    }

    private void ensureInitialized() {
        if (!initialized.get()) {
            synchronized (this) {
                if (!initialized.get()) {
                    tryInitializeAll(false);
                }
            }
        }
    }

    public synchronized void refresh() {
        tryInitializeAll(true);
    }

    public boolean isInitialized() {
        return initialized.get();
    }

    @PreDestroy
    public void close() {
        closeClients();
    }

    private void closeClients() {
        serverStates.values().forEach(state -> {
            try {
                state.client().close();
            }
            catch (Exception e) {
                log.warn("mcp client关闭失败, server={}", state.serverName(), e);
            }
        });
        serverStates.clear();
    }

    private void tryInitializeAll(boolean forceRefresh) {
        if (forceRefresh) {
            closeClients();
            serverCallbacks.clear();
            initialized.set(false);
        }

        if (!properties.isEnabled()) {
            cachedCallbacks.clear();
            initialized.set(true);
            log.info("mcp服务未启用");
            return;
        }

        List<ToolCallback> callbacks = new ArrayList<>();
        List<String> failedServers = new ArrayList<>();
        properties.getServers().forEach((serverName, server) -> {
            McpProperties.ResolvedServer resolved = properties.resolve(serverName, server);
            if (!resolved.enabled()) {
                log.info("mcp server未启用, server={}", serverName);
                return;
            }
            if (resolved.baseUrl() == null || resolved.baseUrl().isBlank()) {
                log.warn("mcp server缺少base-url, server={}", serverName);
                return;
            }

            List<ToolCallback> existingCallbacks = serverCallbacks.get(serverName);
            if (!forceRefresh && existingCallbacks != null) {
                callbacks.addAll(existingCallbacks);
                return;
            }

            ServerInitializeResult result = tryInitialize(resolved);
            callbacks.addAll(result.callbacks());
            if (!result.success()) {
                failedServers.add(serverName);
                serverCallbacks.remove(serverName);
                return;
            }
            serverCallbacks.put(serverName, result.callbacks());
        });

        cachedCallbacks.clear();
        cachedCallbacks.addAll(callbacks);
        initialized.set(failedServers.isEmpty());
        log.info("mcp服务initialize结束, serverSize={}, callbackSize={}, failedServers={}",
                properties.getServers().size(), cachedCallbacks.size(), failedServers);
    }

    private ServerInitializeResult tryInitialize(McpProperties.ResolvedServer server) {
        try {
            log.info("mcp-client开始initialize, server={}, uri={}", server.name(), resolveUri(server));
            McpSyncClient client = getOrCreateClient(server);
            client.initialize();

            List<McpSchema.Tool> tools = client.listTools().tools();
            log.info("远程MCP服务可用工具, server={}, size={}",
                    server.name(), tools == null ? 0 : tools.size());

            List<ToolCallback> callbacks = tools == null ? List.of() : tools.stream()
                    .map(tool -> buildToolCallback(server.name(), client, tool))
                    .toList();
            return new ServerInitializeResult(true, callbacks);
        }
        catch (Exception e) {
            logMcpServerDiagnostic(server);
            closeAndRemoveClient(server.name());
            log.error("mcp服务initialize失败, server={}, 异常:{}", server.name(), e.getMessage());
            return new ServerInitializeResult(false, List.of());
        }
    }

    private McpSyncClient getOrCreateClient(McpProperties.ResolvedServer server) {
        return serverStates.computeIfAbsent(server.name(), ignored -> {
            HttpClientStreamableHttpTransport transport =
                    HttpClientStreamableHttpTransport.builder(server.baseUrl())
                            .endpoint(server.endpoint())
                            .clientBuilder(HttpClient.newBuilder()
                                    .version(HttpClient.Version.HTTP_1_1)
                                    .connectTimeout(Duration.ofSeconds(server.requestTimeoutSeconds())))
                            .httpRequestCustomizer((builder, method, uri, body, context) -> {
                                if (server.authorization() != null && !server.authorization().isBlank()) {
                                    builder.setHeader("Authorization",
                                            "Bearer " + server.authorization());
                                }
                                customizeRequestHeaders(server.name(), builder);
                            })
                            .build();

            McpSyncClient client = McpClient.sync(transport)
                    .requestTimeout(Duration.ofSeconds(server.requestTimeoutSeconds()))
                    .clientInfo(new McpSchema.Implementation(
                            server.clientName(),
                            server.clientVersion()))
                    .build();

            return new ServerState(server.name(), client);
        }).client();
    }

    private void customizeRequestHeaders(String serverName, HttpRequest.Builder builder) {
        if (DCARE_SERVER_NAME.equals(serverName)) {
            builder.setHeader(DCARE_APP_CODE_HEADER, DCARE_APP_CODE);
        }
    }

    private void logMcpServerDiagnostic(McpProperties.ResolvedServer server) {
        try {
            URI uri = resolveUri(server);
            String body = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}";
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(server.requestTimeoutSeconds()))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json, text/event-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));

            if (server.authorization() != null && !server.authorization().isBlank()) {
                requestBuilder.header("Authorization", "Bearer " + server.authorization());
            }
            customizeRequestHeaders(server.name(), requestBuilder);

            HttpResponse<String> response = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(server.requestTimeoutSeconds()))
                    .build()
                    .send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            log.error("mcp-server诊断响应, server={}, uri={}, status={}, headers={}, body={}",
                    server.name(), uri, response.statusCode(), response.headers().map(), truncate(response.body()));
        }
        catch (Exception diagnosticException) {
            log.error("mcp-server诊断请求失败, server={}, uri={}",
                    server.name(), resolveUriQuietly(server), diagnosticException);
        }
    }

    private URI resolveUri(McpProperties.ResolvedServer server) {
        return URI.create(server.baseUrl()).resolve(server.endpoint());
    }

    private String resolveUriQuietly(McpProperties.ResolvedServer server) {
        try {
            return resolveUri(server).toString();
        }
        catch (Exception e) {
            return server.baseUrl() + server.endpoint();
        }
    }

    private String truncate(String body) {
        if (body == null || body.length() <= MAX_DIAGNOSTIC_BODY_LENGTH) {
            return body;
        }
        return body.substring(0, MAX_DIAGNOSTIC_BODY_LENGTH) + "...(truncated)";
    }

    private void closeAndRemoveClient(String serverName) {
        serverCallbacks.remove(serverName);
        ServerState removed = serverStates.remove(serverName);
        if (removed == null) {
            return;
        }
        try {
            removed.client().close();
        }
        catch (Exception e) {
            log.warn("mcp client关闭失败, server={}", serverName, e);
        }
    }

    private ToolCallback buildToolCallback(String serverName, McpSyncClient client, McpSchema.Tool tool) {
        String exposedToolName = serverName + TOOL_NAME_SEPARATOR + tool.name();
        ToolDefinition definition = ToolDefinition.builder()
                .name(exposedToolName)
                .description(tool.description() == null ? exposedToolName : tool.description())
                .inputSchema(JSON.toJSONString(tool.inputSchema()))
                .build();

        ToolCallback callback = new RemoteMcpToolCallback(definition, client, serverName, exposedToolName, tool.name());
        return toolCallbackObservationDecorator.wrap(callback, "mcp", serverName);
    }

    private boolean isAllowed(McpProperties.Agent agent, ToolCallback callback) {
        ToolDefinition definition = callback.getToolDefinition();
        String toolName = definition.name();
        String serverName = resolveServerName(toolName);

        Set<String> allowedServers = toSet(agent.getServers());
        Set<String> allowedTools = toSet(agent.getTools());
        Set<String> excludedTools = toSet(agent.getExcludeTools());

        if (!excludedTools.isEmpty() && excludedTools.contains(toolName)) {
            return false;
        }
        if (!allowedTools.isEmpty()) {
            return allowedTools.contains(toolName);
        }
        return !allowedServers.isEmpty() && allowedServers.contains(serverName);
    }

    private String resolveServerName(String exposedToolName) {
        int index = exposedToolName.indexOf(TOOL_NAME_SEPARATOR);
        if (index <= 0) {
            return "";
        }
        return exposedToolName.substring(0, index);
    }

    private Set<String> toSet(List<String> values) {
        if (values == null || values.isEmpty()) {
            return Set.of();
        }
        Set<String> result = new HashSet<>();
        values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .forEach(result::add);
        return result;
    }

    private record ServerState(String serverName, McpSyncClient client) {
    }

    private record ServerInitializeResult(boolean success, List<ToolCallback> callbacks) {
    }
}
