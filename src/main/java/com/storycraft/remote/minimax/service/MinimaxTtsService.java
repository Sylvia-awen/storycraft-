package com.storycraft.remote.minimax.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * MiniMax 文本转语音服务
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@Service
public class MinimaxTtsService {

    @Value("${minimax.api-key}")
    private String apiKey;

    @Value("${minimax.tts.model:speech-2.5-hd-preview}")
    private String model;

    @Value("${minimax.tts.default-voice-id:male-qn-qingse}")
    private String defaultVoiceId;

    @Value("${minimax.tts.sample-rate:32000}")
    private int defaultSampleRate;

    @Value("${minimax.tts.bitrate:128000}")
    private int defaultBitrate;

    @Value("${minimax.tts.format:mp3}")
    private String defaultFormat;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 生成台词语音（简化版）
     *
     * @param text 台词文本
     * @return 音频字节数组
     */
    public byte[] generateActorLines(String text) {
        return generateActorLines(text, defaultVoiceId, null, 0, null, null);
    }

    /**
     * 生成台词语音（完整版）
     *
     * @param text 台词文本
     * @param voiceId 音色ID，如 "male-qn-qingse", "female-shaonv"
     * @param speed 语速，0.5 ~ 2.0，默认 1.0
     * @param pitch 音调，-10.0 ~ 10.0，默认 0
     * @param volume 音量，0.0 ~ 1.0，默认 1.0
     * @param emotion 情感，如 "happy", "sad", "angry", "neutral"
     * @return 音频字节数组
     */
    public byte[] generateActorLines(String text, String voiceId, Double speed, int pitch, Double volume, String emotion) {
        long startTime = System.currentTimeMillis();
        log.info("开始生成台词语音 - text: {}, voiceId: {}, speed: {}, pitch: {}, volume: {}, emotion: {}",
                text, voiceId, speed, pitch, volume, emotion);

        try {
            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("text", text);
            requestBody.put("stream", false);

            // 音色设置
            Map<String, Object> voiceSetting = new HashMap<>();
            voiceSetting.put("voice_id", voiceId != null ? voiceId : defaultVoiceId);
            voiceSetting.put("speed", speed != null ? speed : 1.0);
            voiceSetting.put("vol", volume != null ? volume : 1.0);
            voiceSetting.put("pitch", pitch);
            if (emotion != null && !emotion.isEmpty()) {
                voiceSetting.put("emotion", emotion);
            }
            requestBody.put("voice_setting", voiceSetting);

            // 音频设置
            Map<String, Object> audioSetting = new HashMap<>();
            audioSetting.put("sample_rate", defaultSampleRate);
            audioSetting.put("bitrate", defaultBitrate);
            audioSetting.put("format", defaultFormat);
            audioSetting.put("channel", 1);
            requestBody.put("audio_setting", audioSetting);

            requestBody.put("subtitle_enable", false);

            // 发送请求
            String url = "https://api.minimaxi.com/v1/t2a_v2";
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            headers.setContentType(MediaType.APPLICATION_JSON);

            String requestJson = objectMapper.writeValueAsString(requestBody);
            log.info("请求 MiniMax TTS API - URL: {}", url);

            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                log.error("MiniMax TTS API 请求失败 - statusCode: {}, body: {}",
                        response.getStatusCode(), response.getBody());
                throw new RuntimeException("MiniMax TTS API 请求失败: " + response.getStatusCode());
            }

            // 解析响应
            JsonNode responseJson = objectMapper.readTree(response.getBody());
            String audioHex = responseJson.path("data").path("audio").asText();

            if (audioHex == null || audioHex.isEmpty()) {
                log.error("响应中未找到音频数据 - response: {}", response.getBody());
                throw new RuntimeException("响应中未找到音频数据");
            }

            // 将十六进制字符串转换为字节数组
            byte[] audioBytes = hexStringToByteArray(audioHex);

            long endTime = System.currentTimeMillis();
            log.info("台词语音生成成功 - 音频大小: {} bytes, 耗时: {} ms ({} s)",
                    audioBytes.length, endTime - startTime,
                    String.format("%.2f", (endTime - startTime) / 1000.0));

            return audioBytes;

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("台词语音生成失败 - 耗时: {} ms", endTime - startTime, e);
            throw new RuntimeException("台词语音生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 生成语音（文本转语音）
     *
     * @param text 要合成的文本
     * @param voiceId 音色ID
     * @param speed 语速
     * @param volume 音量
     * @param pitch 音调
     * @param emotion 情绪
     * @return 音频字节数组
     */
    public byte[] generateTTS(String text, String voiceId, Double speed, Double volume, int pitch, String emotion) {
        long startTime = System.currentTimeMillis();
        log.info("开始语音合成 - text: {}, voiceId: {}, speed: {}, volume: {}, pitch: {}, emotion: {}",
                text, voiceId, speed, volume, pitch, emotion);

        try {
            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("text", text);
            requestBody.put("stream", false);

            // 音色设置
            Map<String, Object> voiceSetting = new HashMap<>();
            voiceSetting.put("voice_id", voiceId);
            voiceSetting.put("speed", speed != null ? speed : 1.0);
            voiceSetting.put("vol", volume != null ? volume : 1.0);
            voiceSetting.put("pitch", pitch);
            if (emotion != null && !emotion.isEmpty()) {
                voiceSetting.put("emotion", emotion);
            }
            requestBody.put("voice_setting", voiceSetting);

            // 音频设置
            Map<String, Object> audioSetting = new HashMap<>();
            audioSetting.put("sample_rate", defaultSampleRate);
            audioSetting.put("bitrate", defaultBitrate);
            audioSetting.put("format", defaultFormat);
            audioSetting.put("channel", 1);
            requestBody.put("audio_setting", audioSetting);

            requestBody.put("subtitle_enable", false);

            // 发送请求
            String url = "https://api.minimaxi.com/v1/t2a_v2";
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            headers.setContentType(MediaType.APPLICATION_JSON);

            String requestJson = objectMapper.writeValueAsString(requestBody);
            log.info("请求 MiniMax TTS API - URL: {}", url);

            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                log.error("MiniMax TTS API 请求失败 - statusCode: {}, body: {}",
                        response.getStatusCode(), response.getBody());
                throw new RuntimeException("MiniMax TTS API 请求失败: " + response.getStatusCode());
            }

            // 解析响应
            JsonNode responseJson = objectMapper.readTree(response.getBody());
            String audioHex = responseJson.path("data").path("audio").asText();

            if (audioHex == null || audioHex.isEmpty()) {
                log.error("响应中未找到音频数据 - response: {}", response.getBody());
                throw new RuntimeException("响应中未找到音频数据");
            }

            // 将十六进制字符串转换为字节数组
            byte[] audioBytes = hexStringToByteArray(audioHex);

            long endTime = System.currentTimeMillis();
            log.info("语音合成成功 - 音频大小: {} bytes, 耗时: {} ms ({} s)",
                    audioBytes.length, endTime - startTime,
                    String.format("%.2f", (endTime - startTime) / 1000.0));

            return audioBytes;

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("语音合成失败 - 耗时: {} ms", endTime - startTime, e);
            throw new RuntimeException("语音合成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 音色设计
     * 根据自然语言描述生成定制音色
     *
     * @param prompt 音色描述，例如："中年大叔音"、"甜美女声"
     * @param previewText 试听音频文本
     * @return Map包含 voiceId 和 trialAudio(hex编码)
     */
    public Map<String, String> designVoice(String prompt, String previewText) {
        long startTime = System.currentTimeMillis();
        log.info("开始音色设计 - prompt: {}, previewText: {}", prompt, previewText);

        try {
            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("prompt", prompt);
            requestBody.put("preview_text", previewText);
            requestBody.put("aigc_watermark", false);
            // 不传入 voice_id，让系统自动生成

            // 发送请求
            String url = "https://api.minimaxi.com/v1/voice_design";
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            headers.setContentType(MediaType.APPLICATION_JSON);

            String requestJson = objectMapper.writeValueAsString(requestBody);
            log.info("请求 MiniMax Voice Design API - URL: {}", url);

            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                log.error("MiniMax Voice Design API 请求失败 - statusCode: {}, body: {}",
                        response.getStatusCode(), response.getBody());
                throw new RuntimeException("MiniMax Voice Design API 请求失败: " + response.getStatusCode());
            }

            // 解析响应
            JsonNode responseJson = objectMapper.readTree(response.getBody());

            // 检查状态码
            JsonNode baseResp = responseJson.path("base_resp");
            int statusCode = baseResp.path("status_code").asInt(-1);
            if (statusCode != 0) {
                String statusMsg = baseResp.path("status_msg").asText("未知错误");
                log.error("音色设计API返回错误 - statusCode: {}, statusMsg: {}", statusCode, statusMsg);
                throw new RuntimeException("音色设计失败: " + statusMsg);
            }

            String voiceId = responseJson.path("voice_id").asText();
            String trialAudio = responseJson.path("trial_audio").asText();

            if (voiceId == null || voiceId.isEmpty()) {
                log.error("响应中未找到voice_id - response: {}", response.getBody());
                throw new RuntimeException("响应中未找到voice_id");
            }

            Map<String, String> result = new HashMap<>();
            result.put("voiceId", voiceId);
            result.put("trialAudio", trialAudio);

            long endTime = System.currentTimeMillis();
            log.info("音色设计成功 - voiceId: {}, 耗时: {} ms ({} s)",
                    voiceId, endTime - startTime,
                    String.format("%.2f", (endTime - startTime) / 1000.0));

            return result;

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("音色设计失败 - 耗时: {} ms", endTime - startTime, e);
            throw new RuntimeException("音色设计失败: " + e.getMessage(), e);
        }
    }

    /**
     * 将十六进制字符串转换为字节数组
     *
     * @param hex 十六进制字符串
     * @return 字节数组
     */
    private byte[] hexStringToByteArray(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }
}
