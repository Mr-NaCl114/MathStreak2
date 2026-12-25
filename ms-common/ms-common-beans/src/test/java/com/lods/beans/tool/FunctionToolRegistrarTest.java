package com.lods.beans.tool;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FunctionToolRegistrarTest {

    @Test
    void exposesCallbacksFromEveryRegisteredTemplate() {
        FunctionToolRegistrar registrar = new FunctionToolRegistrar(List.of(
                template("first_tool"),
                template("second_tool")));

        ToolCallback[] callbacks = registrar.getToolCallbacks();

        assertAll(
                () -> assertEquals(2, callbacks.length),
                () -> assertEquals("first_tool", callbacks[0].getToolDefinition().name()),
                () -> assertEquals("second_tool", callbacks[1].getToolDefinition().name()));
    }

    private FunctionToolTemplate<Map<String, Object>, Map<String, Object>> template(
            String name) {
        return new FunctionToolTemplate<>() {
            @Override
            protected String toolName() {
                return name;
            }

            @Override
            protected String toolDescription() {
                return name + " description";
            }

            @Override
            protected Type inputType() {
                return Map.class;
            }

            @Override
            public Map<String, Object> apply(
                    Map<String, Object> input,
                    ToolContext context) {
                return input;
            }
        };
    }
}
