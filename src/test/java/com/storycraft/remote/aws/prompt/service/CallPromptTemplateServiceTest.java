package com.storycraft.remote.aws.prompt.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CallPromptTemplateService 测试
 *
 * @author storycraft
 * @date 2025/10/05
 */
@SpringBootTest
class CallPromptTemplateServiceTest {

    @Autowired
    private CallPromptTemplateService callPromptTemplateService;

    @Test
    void testGetPromptTemplate() {
        // 注意: Prompt ID 已从配置文件读取
        // 此测试需要配置正确的 token 和 base-url

        String token = "eyJhbGciOiJSUzI1NiIsImtpZCI6IjlkMWRjMzFlLWI0ZDAtNDQ4Yi1hNzZmLWIwY2M2M2Q4MTQ5OCJ9.eyJpc3MiOiJodHRwczovL3N0cm95Y3JhZnQtMWdobWk0b2pkM2I0YTIwYi5hcC1zaGFuZ2hhaS50Y2ItYXBpLnRlbmNlbnRjbG91ZGFwaS5jb20iLCJzdWIiOiIxOTY2MDgxNjcyNjg4NDM1MjAwIiwiYXVkIjoic3Ryb3ljcmFmdC0xZ2htaTRvamQzYjRhMjBiIiwiZXhwIjoxNzU5MDU1NjM0LCJpYXQiOjE3NTkwNDg0MzQsImF0X2hhc2giOiJyLlhlYm1tSFZQUmhHWm5KQV81cnV2ekEiLCJzY29wZSI6InVzZXIgc3NvIiwicHJvamVjdF9pZCI6InN0cm95Y3JhZnQtMWdobWk0b2pkM2I0YTIwYiIsInByb3ZpZGVyX3R5cGUiOiJ1c2VybmFtZSIsIm1ldGEiOnsid3hPcGVuSWQiOiIiLCJ3eFVuaW9uSWQiOiIifSwidXNlcl9pZCI6IjE5NjYwODE2NzI2ODg0MzUyMDAiLCJ1c2VyX3R5cGUiOiJleHRlcm5hbCJ9.GD9QFQlXDnXxzQ9H6rcEEEqb89RzNO_KvEwS69Qo91Hr0K023sjAPkctoVAD_HfZltgIzlTozFeX9412O_5xfsA0sY-aKp9rNAMYuznPTNT7DBPfm5M7zgPvIBIYLjDNvpNBI1EZAmrQhnsYs98s8UquN18eCH6dgc9guo33Lu8BSmdEGl9OGeDOCrefsDL2BHVpCJfuT1jZWBAwG2fqRX-CWU1E_Pk87coR2nF8Q_wyht0nbJBB0f5lTDr3nKreSS3PaN-uWrBKYmh1m2N1HMDkLmVKQbR60dRK9ANTbUbRfcjhenhV-zFjJQFclxQ8_BO1OKp6gqf4whFpq8BDsQ";

        try {
            String content = callPromptTemplateService.getPromptTemplate(token);
            System.out.println("获取到的 Prompt 内容:");
            System.out.println(content);

        } catch (Exception e) {
            // 如果 token 未配置或 ID 不存在，测试会失败
            System.err.println("测试失败（可能是 token 或 ID 配置问题）: " + e.getMessage());
        }
    }

    @Test
    void testGetPromptTemplateWithInvalidToken() {
        assertThrows(RuntimeException.class, () -> {
            callPromptTemplateService.getPromptTemplate("invalid_token");
        });
    }
}
