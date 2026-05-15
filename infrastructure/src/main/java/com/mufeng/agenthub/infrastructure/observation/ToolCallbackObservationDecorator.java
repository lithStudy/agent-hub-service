package com.mufeng.agenthub.infrastructure.observation;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.stereotype.Component;

/**
 * Wrap ToolCallback and emit a dedicated span for each tool call.
 */
@Component
@RequiredArgsConstructor
public class ToolCallbackObservationDecorator {

    private static final int MAX_PREVIEW_LENGTH = 512;

    private final ObservationRegistry observationRegistry;

    public ToolCallback wrap(ToolCallback delegate, String toolKind, String serverName) {
        return new ObservedToolCallback(delegate, toolKind, serverName, observationRegistry);
    }

    private static final class ObservedToolCallback implements ToolCallback {

        private final ToolCallback delegate;
        private final String toolKind;
        private final String serverName;
        private final ObservationRegistry observationRegistry;

        private ObservedToolCallback(ToolCallback delegate, String toolKind, String serverName,
                                     ObservationRegistry observationRegistry) {
            this.delegate = delegate;
            this.toolKind = StringUtils.defaultIfBlank(toolKind, "unknown");
            this.serverName = StringUtils.defaultIfBlank(serverName, "local");
            this.observationRegistry = observationRegistry;
        }

        @Override
        public ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public ToolMetadata getToolMetadata() {
            return delegate.getToolMetadata();
        }

        @Override
        public String call(String toolInput) {
            String toolName = resolveToolName();
            Observation observation = Observation.createNotStarted("ai.tool.call", observationRegistry)
                    .lowCardinalityKeyValue("tool.name", toolName)
                    .lowCardinalityKeyValue("tool.kind", toolKind)
                    .lowCardinalityKeyValue("tool.server", serverName)
                    .highCardinalityKeyValue("tool.input.preview", preview(toolInput));
            observation.start();
            try (Observation.Scope ignored = observation.openScope()) {
                String result = delegate.call(toolInput);
                observation.highCardinalityKeyValue("tool.output.preview", preview(result));
                observation.lowCardinalityKeyValue("tool.status", "success");
                return result;
            } catch (RuntimeException ex) {
                observation.error(ex);
                observation.lowCardinalityKeyValue("tool.status", "error");
                throw ex;
            } finally {
                observation.stop();
            }
        }

        private String resolveToolName() {
            ToolDefinition definition = delegate.getToolDefinition();
            return definition == null || StringUtils.isBlank(definition.name()) ? "unknown" : definition.name();
        }

        private String preview(String value) {
            if (StringUtils.isBlank(value)) {
                return "";
            }
            String compact = value.replaceAll("\\s+", " ").trim();
            if (compact.length() <= MAX_PREVIEW_LENGTH) {
                return compact;
            }
            return compact.substring(0, MAX_PREVIEW_LENGTH) + "...(truncated)";
        }
    }
}
