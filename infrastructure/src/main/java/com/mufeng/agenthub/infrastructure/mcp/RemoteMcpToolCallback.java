package com.mufeng.agenthub.infrastructure.mcp;

import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
public class RemoteMcpToolCallback implements ToolCallback {

    private final ToolDefinition toolDefinition;
    private final McpSyncClient mcpSyncClient;
    private final String serverName;
    private final String exposedToolName;
    private final String remoteToolName;

    @Override
    public ToolDefinition getToolDefinition() {
        return toolDefinition;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String call(String toolInput) {
        try {
            log.info("远端MCP服务开始, server={}, toolName={}, remoteToolName={}",
                    serverName, exposedToolName, remoteToolName);
            log.debug("远端MCP服务入参, server={}, toolName={}, toolInput={}",
                    serverName, exposedToolName, toolInput);

            Map<String, Object> arguments;
            if (toolInput == null || toolInput.isBlank()) {
                arguments = new HashMap<>();
            }
            else {
                arguments = JSON.parseObject(toolInput, Map.class);
            }
            log.debug("远端MCP服务参数, toolName={}, arguments={}",
                    exposedToolName, JSON.toJSONString(arguments));

            McpSchema.CallToolResult result =
                    mcpSyncClient.callTool(new McpSchema.CallToolRequest(remoteToolName, arguments));

            String response = result == null ? "" : JSON.toJSONString(result);
            log.info("远端MCP服务完成, server={}, toolName={}", serverName, exposedToolName);
            log.debug("远端MCP服务结果, server={}, toolName={}, result={}",
                    serverName, exposedToolName, response);
            return response;
        }
        catch (Exception e) {
            log.error("远端MCP服务失败, server={}, toolName={}, remoteToolName={}, toolInput={}",
                    serverName, exposedToolName, remoteToolName, toolInput, e);
            return "远端MCP服务暂时不可用，请稍后重试。";
        }
    }

}
