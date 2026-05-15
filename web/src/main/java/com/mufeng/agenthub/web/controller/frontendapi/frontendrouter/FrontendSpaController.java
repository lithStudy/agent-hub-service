package com.mufeng.agenthub.web.controller.frontendapi.frontendrouter;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;

/**
 * SPA 路由转发控制器
 * 用于处理Vue Router的前端路由，确保所有非静态文件的请求都返回 index.html
 */
@Controller
@RequestMapping("/frontend")
public class FrontendSpaController {

    /**
     * 处理根路径访问 /agent-hub/frontend
     */
    @GetMapping("")
    @ResponseBody
    public ResponseEntity<Resource> indexRoot() throws IOException {
        return serveIndexHtml();
    }

    /**
     * 处理根路径 / 访问 /agent-hub/frontend/
     */
    @GetMapping("/")
    @ResponseBody
    public ResponseEntity<Resource> indexSlash() throws IOException {
        return serveIndexHtml();
    }

    /**
     * 返回 index.html 文件
     */
    private ResponseEntity<Resource> serveIndexHtml() throws IOException {
        Resource resource = new ClassPathResource("static/knowledge-graph/index.html");
        if (!resource.exists()) {
            throw new IOException("index.html not found at classpath:static/knowledge-graph/index.html");
        }
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(resource);
    }
}
