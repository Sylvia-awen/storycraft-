package com.storycraft.util.video.processor;

import java.io.IOException;
import java.nio.file.Path;

/**
 * 轨道处理器接口
 * 定义视频合成中各种轨道的处理规范
 *
 * @param <T> 轨道数据类型
 * @author szzj
 * @date 2025/10/10
 */
public interface TrackProcessor<T> {

    /**
     * 处理轨道数据
     *
     * @param trackData 轨道数据
     * @param workingDir 工作目录
     * @return 处理结果文件路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    Path process(T trackData, Path workingDir) throws IOException, InterruptedException;

    /**
     * 检查轨道数据是否有效
     *
     * @param trackData 轨道数据
     * @return true如果有效
     */
    boolean isValid(T trackData);
}
