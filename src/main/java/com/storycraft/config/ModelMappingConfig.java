package com.storycraft.config;

import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * 模型名称到模型ID的映射配置
 *
 * @author szzj
 * @date 2025/10/08
 */
@Configuration
public class ModelMappingConfig {

    private static final Map<String, String> IMAGE_MODEL_NAME_TO_ID_MAP = new HashMap<>();
    private static final Map<String, String> VIDEO_MODEL_NAME_TO_ID_MAP = new HashMap<>();

    static {
        // 火山引擎图片生成模型映射
        IMAGE_MODEL_NAME_TO_ID_MAP.put("doubao-seedream-4.0", "doubao-seedream-4-0-250828");
        IMAGE_MODEL_NAME_TO_ID_MAP.put("doubao-seedream-3.0-t2i", "doubao-seedream-3-0-t2i-250415");
        IMAGE_MODEL_NAME_TO_ID_MAP.put("doubao-seededit-3.0-i2i", "doubao-seededit-3-0-i2i-250628");

        // 火山引擎视频生成模型映射
        VIDEO_MODEL_NAME_TO_ID_MAP.put("doubao-seedance-1.0-pro", "doubao-seedance-1-0-pro-250528");
        VIDEO_MODEL_NAME_TO_ID_MAP.put("doubao-seedance-1.0-lite-text", "doubao-seedance-1-0-lite-t2v-250428");
        VIDEO_MODEL_NAME_TO_ID_MAP.put("doubao-seedance-1.0-lite-image", "doubao-seedance-1-0-lite-i2v-250428");
    }

    /**
     * 根据图片模型名称获取模型ID
     *
     * @param modelName 模型名称
     * @return 模型ID,如果找不到则返回原始名称
     */
    public String getModelId(String modelName) {
        if (modelName == null || modelName.isEmpty()) {
            return null;
        }
        return IMAGE_MODEL_NAME_TO_ID_MAP.getOrDefault(modelName, modelName);
    }

    /**
     * 根据视频模型名称获取模型ID
     *
     * @param modelName 模型名称
     * @return 模型ID,如果找不到则返回原始名称
     */
    public String getVideoModelId(String modelName) {
        if (modelName == null || modelName.isEmpty()) {
            return null;
        }
        return VIDEO_MODEL_NAME_TO_ID_MAP.getOrDefault(modelName, modelName);
    }

    /**
     * 检查图片模型名称是否存在
     *
     * @param modelName 模型名称
     * @return true如果存在映射
     */
    public boolean hasModelMapping(String modelName) {
        return IMAGE_MODEL_NAME_TO_ID_MAP.containsKey(modelName);
    }

    /**
     * 检查视频模型名称是否存在
     *
     * @param modelName 模型名称
     * @return true如果存在映射
     */
    public boolean hasVideoModelMapping(String modelName) {
        return VIDEO_MODEL_NAME_TO_ID_MAP.containsKey(modelName);
    }

    /**
     * 获取所有支持的图片模型名称
     *
     * @return 模型名称集合
     */
    public Map<String, String> getAllModelMappings() {
        return new HashMap<>(IMAGE_MODEL_NAME_TO_ID_MAP);
    }

    /**
     * 获取所有支持的视频模型名称
     *
     * @return 模型名称集合
     */
    public Map<String, String> getAllVideoModelMappings() {
        return new HashMap<>(VIDEO_MODEL_NAME_TO_ID_MAP);
    }

    /**
     * 检查视频模型是否支持 duration 参数
     *
     * @param modelId 模型ID
     * @return true 如果支持 duration 参数
     */
    public boolean supportsVideoDuration(String modelId) {
        if (modelId == null || modelId.isEmpty()) {
            return false;
        }
        // doubao-seedance-1-0-pro 不支持 duration 参数
        // lite 模型支持 duration 参数
        return !modelId.contains("doubao-seedance-1-0-pro");
    }
}
