package com.storycraft.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 主机检测工具类
 * 根据当前运行环境自动选择合适的主机地址
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Component
public class HostDetector {

    /**
     * 生产环境主机地址
     */
    private static final String PRODUCTION_HOST = "43.167.212.77";

    /**
     * 本地开发环境主机地址
     */
    private static final String LOCAL_HOST = "localhost";

    /**
     * 检测并返回当前环境的主机地址
     *
     * @return 主机地址
     */
    public String detectHost() {
        return PRODUCTION_HOST;
    }

    /**
     * 判断是否为 macOS 系统
     *
     * @param osName 操作系统名称
     * @return true 如果是 macOS
     */
    private boolean isMacOS(String osName) {
        return osName.contains("mac") || osName.contains("darwin");
    }
}
