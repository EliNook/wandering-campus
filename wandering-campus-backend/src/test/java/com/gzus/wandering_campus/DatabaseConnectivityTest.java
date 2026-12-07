package com.gzus.wandering_campus;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseConnectivityTest {

    @Test
    void selectOne() throws Exception {
        Map<String, String> env = loadEnv();

        String host = env.get("DB_HOST");
        String port = env.get("DB_PORT");
        String user = env.get("DB_USER");
        String password = env.getOrDefault("DB_PASSWORD", "");
        String dbName = env.get("DB_NAME");

        String url = String.format(
                "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8",
                host, port, dbName);

        System.out.println("== 数据库连通性测试 ==");
        System.out.println("JDBC URL: " + url);
        System.out.println("用户名: " + user);
        System.out.println("连接中...");

        try (Connection connection = DriverManager.getConnection(url, user, password);
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT 1")) {

            assertTrue(rs.next(), "SELECT 1 应返回一行结果");
            int result = rs.getInt(1);
            System.out.println("连接成功，SELECT 1 返回: " + result);
            assertEquals(1, result, "SELECT 1 返回值应为 1");
        }
    }

    private Map<String, String> loadEnv() throws Exception {
        Map<String, String> env = new HashMap<>();
        Path envPath = Paths.get(".env").toAbsolutePath();
        System.out.println("读取 .env: " + envPath);
        assertTrue(Files.exists(envPath), "未找到 .env 文件: " + envPath);

        String content = decode(Files.readAllBytes(envPath)).replace("\uFEFF", "");
        for (String line : content.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            int idx = trimmed.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            env.put(trimmed.substring(0, idx).trim(), trimmed.substring(idx + 1).trim());
        }
        return env;
    }

    private String decode(byte[] bytes) {
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xFE) {
            return new String(bytes, StandardCharsets.UTF_16LE);
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE && (bytes[1] & 0xFF) == 0xFF) {
            return new String(bytes, StandardCharsets.UTF_16BE);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}