package com.leo.admin.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String name = "Leo";
    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private Agents agents = new Agents();

    @Data
    public static class Jwt {
        private String secret = "change-me";
        private int expireMinutes = 120;
        private String algorithm = "HS256";
    }

    @Data
    public static class Cors {
        private List<String> origins = new ArrayList<String>(
                Collections.singletonList("http://localhost:5173"));
    }

    @Data
    public static class Agents {
        /** 导出 AGENTS.md 与 indexes/ 的目录（相对路径相对仓库根） */
        private String exportDir = "docs/agents";
        /** 导入源 AGENTS.md 绝对路径 */
        private String importPath = "D:/wanma/rpatask/AGENTS.md";
    }
}
