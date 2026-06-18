package com.example.mcsj.config;

import com.example.mcsj.mcp.RbacMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpToolConfig {

    @Bean
    ToolCallbackProvider rbacToolCallbackProvider(RbacMcpTools rbacMcpTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(rbacMcpTools)
                .build();
    }
}
