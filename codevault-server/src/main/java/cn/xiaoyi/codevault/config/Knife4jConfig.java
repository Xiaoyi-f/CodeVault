package cn.xiaoyi.codevault.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

// 接口文档只在开发与测试环境开放
@Configuration
@Profile({"dev", "test"})
public class Knife4jConfig {

    @Bean
    public OpenAPI codeVaultOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("CodeVault 接口文档")
                .description("代码片段与行级注解学习库")
                .version("1.0.0")
                .contact(new Contact().name("小翊")));
    }
}
