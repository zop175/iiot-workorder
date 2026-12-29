package com.wzut.iiot.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 应用启动就绪后，在控制台打印可直接点击的访问地址。
 * 端口、上下文路径、Swagger 路径均从配置读取，修改 application.yml 后自动跟随。
 * 前端由 Vite 独立进程提供，这里只作静态提示。
 */
@Component
public class StartupUrlPrinter {

    private static final String FRONTEND_URL = "http://localhost:5173";

    @EventListener(ApplicationReadyEvent.class)
    public void printUrls(ApplicationReadyEvent event) {
        try {
            Environment env = event.getApplicationContext().getEnvironment();
            int port = event.getApplicationContext() instanceof WebServerApplicationContext web
                    ? web.getWebServer().getPort()
                    : env.getProperty("server.port", Integer.class, 8080);

            String base = "http://localhost:" + port
                    + normalizePrefix(env.getProperty("server.servlet.context-path", ""));
            String swagger = base + normalizePath(env.getProperty("springdoc.swagger-ui.path", "/swagger-ui.html"));
            String apiDocs = base + normalizePath(env.getProperty("springdoc.api-docs.path", "/v3/api-docs"));

            System.out.println();
            System.out.println("========== Application started, available URLs ==========");
            System.out.println("  API base    : " + base);
            System.out.println("  Swagger UI  : " + swagger);
            System.out.println("  API Docs    : " + apiDocs);
            System.out.println("  Frontend    : " + FRONTEND_URL + "   (start separately: npm run dev)");
            System.out.println("========================================================");
            System.out.println();
        } catch (Exception e) {
            // 打印失败绝不影响应用启动
            System.out.println("[StartupUrlPrinter] skip url printing: " + e.getMessage());
        }
    }

    /** 上下文路径：保证以 / 开头、不以 / 结尾，根路径返回空串 */
    private String normalizePrefix(String path) {
        if (path == null || path.isBlank() || "/".equals(path)) return "";
        String p = path.startsWith("/") ? path : "/" + path;
        return p.endsWith("/") ? p.substring(0, p.length() - 1) : p;
    }

    /** 子路径：保证以 / 开头 */
    private String normalizePath(String path) {
        if (path == null || path.isBlank()) return "";
        return path.startsWith("/") ? path : "/" + path;
    }
}
