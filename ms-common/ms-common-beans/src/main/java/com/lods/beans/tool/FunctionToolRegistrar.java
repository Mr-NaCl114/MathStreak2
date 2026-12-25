package com.lods.beans.tool;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

import java.util.Arrays;
import java.util.List;

/**
 * 聚合所有 {@link FunctionToolTemplate} 子类 Bean，作为单个原生工具提供者交给 ChatClient。
 * 核心跳转：Spring 注入的工具列表 -> FunctionToolRegistrar -> ChatClient#tools。
 */
@RequiredArgsConstructor
public class FunctionToolRegistrar implements ToolCallbackProvider {

    private final List<FunctionToolTemplate<?, ?>> toolTemplates;

    @Override
    public ToolCallback[] getToolCallbacks() {
        return toolTemplates.stream()
                .flatMap(template -> Arrays.stream(template.getToolCallbacks()))
                .toArray(ToolCallback[]::new);
    }
}
