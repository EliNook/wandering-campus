package com.gzus.wandering_campus;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI imageStationOpenAPI() {
        // 注册 HTTP Bearer 方案，Swagger 右上角出现 Authorize 按钮
        SecurityScheme bearerScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("粘贴登录接口返回的 token 原文（无需 Bearer 前缀）");
        return new OpenAPI()
                .info(new Info()
                        .title("图片小站 API")
                        .description("图片小站后端接口文档，用于调试")
                        .version("v0.0.1"))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth", bearerScheme));
    }
}
