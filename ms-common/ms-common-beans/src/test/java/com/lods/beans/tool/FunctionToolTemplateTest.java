package com.lods.beans.tool;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.util.JsonHelper;

import java.lang.reflect.Type;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FunctionToolTemplateTest {

    @Test
    void invokesNativeCallbackProviderWithToolContext() {
        RecordingTool tool = new RecordingTool();
        ToolCallbackProvider provider = tool;

        ToolCallback[] callbacks = provider.getToolCallbacks();

        assertEquals(1, callbacks.length);
        ToolCallback callback = callbacks[0];
        assertInstanceOf(FunctionToolCallback.class, callback);
        assertAll(
                () -> assertEquals("echo_city", callback.getToolDefinition().name()),
                () -> assertEquals("回显城市与会话", callback.getToolDefinition().description()),
                () -> assertTrue(callback.getToolDefinition().inputSchema().contains("city")));

        ToolContext context = new ToolContext(Map.of(
                "sessionId", "session-1",
                "runId", "run-1"));

        String result = callback.call("{\"city\":\"Shanghai\"}", context);

        assertNotNull(tool.receivedInput);
        assertAll(
                () -> assertEquals("Shanghai", tool.receivedInput.getCity()),
                () -> assertSame(context, tool.receivedContext));
        assertEquals(
                Map.of("city", "Shanghai", "sessionId", "session-1"),
                new JsonHelper().fromJsonToMap(result));
    }

    private static final class RecordingTool
            extends FunctionToolTemplate<EchoRequest, Map<String, Object>> {

        private EchoRequest receivedInput;
        private ToolContext receivedContext;

        @Override
        public Map<String, Object> apply(EchoRequest input, ToolContext context) {
            receivedInput = input;
            receivedContext = context;
            return Map.of(
                    "city", input.getCity(),
                    "sessionId", context.getContext().get("sessionId"));
        }

        @Override
        protected String toolName() {
            return "echo_city";
        }

        @Override
        protected String toolDescription() {
            return "回显城市与会话";
        }

        @Override
        protected Type inputType() {
            return EchoRequest.class;
        }
    }

    public static final class EchoRequest {

        private String city;

        public EchoRequest() {
        }

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }
    }
}
