package com.storycraft.llm.util;

import cn.hutool.core.io.FileUtil;
import com.alibaba.fastjson2.JSON;
import org.junit.jupiter.api.Test;

/**
 * 简单剧本解析测试，不依赖 Spring 或外部服务。
 * 仅打印解析结果供人工分析。
 */
class ScriptParserStandaloneTest {

    @Test
    void shouldPrintParseResultForManualAnalysis() {
        String script = FileUtil.readUtf8String("demo.txt");

        ScriptParser.ParseResult parseResult = ScriptParser.parse(script, 1L);
        System.out.println(JSON.toJSONString(parseResult));
    }
}
