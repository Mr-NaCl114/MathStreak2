package com.lods.beans.tool;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.function.FunctionToolCallback;

import java.lang.reflect.Type;
import java.util.function.BiFunction;

/**
 * Spring AI 原生函数工具模板，直接提供 ChatClient 可接收的 ToolCallbackProvider。
 * 核心跳转：模块工具实现 -> FunctionToolTemplate -> ChatClient#tools。
 */
public abstract class FunctionToolTemplate<I, O>
        implements BiFunction<I, ToolContext, O>, ToolCallbackProvider {

    @Override
    public final ToolCallback[] getToolCallbacks() {
        ToolCallback callback = FunctionToolCallback.builder(toolName(), this)
                .description(toolDescription())
                .inputType(inputType())
                .build();
        return new ToolCallback[]{callback};
    }

    protected abstract String toolName();

    protected abstract String toolDescription();

    protected abstract Type inputType();
}
