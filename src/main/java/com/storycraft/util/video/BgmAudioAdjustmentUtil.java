package com.storycraft.util.video;

import com.storycraft.util.video.model.AudioTrack;
import lombok.extern.slf4j.Slf4j;

/**
 * BGM音频时长调整工具类
 * 处理BGM实际时长与设定时长的差异
 * - 不足时：使用循环播放
 * - 超长时：截断到预期时长
 *
 * @author storycraft
 * @date 2025/10/25
 */
@Slf4j
public class BgmAudioAdjustmentUtil {

    /**
     * BGM时长调整信息
     */
    public static class BgmAdjustmentInfo {
        /** 预期时长（毫秒） */
        public final long expectedDuration;
        /** 实际时长（毫秒） */
        public final long actualDuration;
        /** 是否需要调整 */
        public final boolean needsAdjustment;
        /** 调整类型: LOOP-循环, TRIM-截断, NONE-无需调整 */
        public final String adjustmentType;
        /** FFmpeg过滤器片段 */
        public final String filterSegment;
        /** 循环次数（当adjustmentType为LOOP时有效） */
        public final int loopCount;

        public BgmAdjustmentInfo(long expectedDuration, long actualDuration,
                               boolean needsAdjustment, String adjustmentType,
                               String filterSegment, int loopCount) {
            this.expectedDuration = expectedDuration;
            this.actualDuration = actualDuration;
            this.needsAdjustment = needsAdjustment;
            this.adjustmentType = adjustmentType;
            this.filterSegment = filterSegment;
            this.loopCount = loopCount;
        }
    }

    /**
     * 计算BGM时长调整信息
     *
     * @param audioTrack 音频轨道（包含startTime, endTime, actualDuration）
     * @param videoDuration 视频实际时长（毫秒），作为上限约束
     * @return BGM调整信息
     */
    public static BgmAdjustmentInfo calculateAdjustment(AudioTrack audioTrack, long videoDuration) {
        if (audioTrack == null || audioTrack.getStartTime() == null ||
            audioTrack.getEndTime() == null || audioTrack.getActualDuration() == null) {
            log.warn("BGM轨道信息不完整，跳过调整");
            return new BgmAdjustmentInfo(0, 0, false, "NONE", "", 0);
        }

        // 预期时长 = BGM时间轴内 与 视频时长的交集
        long timelineEndTime = audioTrack.getEndTime();
        long effectiveEndTime = Math.min(timelineEndTime, videoDuration);
        long expectedDuration = effectiveEndTime - audioTrack.getStartTime();
        long actualDuration = audioTrack.getActualDuration();

        // 容差：50毫秒以内认为相等
        if (Math.abs(expectedDuration - actualDuration) <= 50) {
            log.info("BGM时长匹配，无需调整: 预期={}ms, 实际={}ms", expectedDuration, actualDuration);
            return new BgmAdjustmentInfo(expectedDuration, actualDuration, false, "NONE", "", 0);
        }

        if (actualDuration < expectedDuration) {
            // 情况1：实际时长不足，需要循环播放
            // 注意：实际的循环处理在 AudioTrackProcessor.adjustBgmDuration 中进行
            int loopCount = calculateLoopCount(actualDuration, expectedDuration);
            log.info("BGM时长不足，需要循环播放: 预期={}ms, 实际={}ms, 循环次数={}",
                    expectedDuration, actualDuration, loopCount);
            return new BgmAdjustmentInfo(expectedDuration, actualDuration, true, "LOOP", "", loopCount);
        } else {
            // 情况2：实际时长超长，需要截断
            String filterSegment = generateTrimFilter(expectedDuration);
            log.info("BGM时长超长，截断处理: 预期={}ms, 实际={}ms", expectedDuration, actualDuration);
            return new BgmAdjustmentInfo(expectedDuration, actualDuration, true, "TRIM", filterSegment, 0);
        }
    }

    /**
     * 计算循环次数
     * 确保循环后的总时长 >= 预期时长
     *
     * @param actualDuration 实际时长
     * @param expectedDuration 预期时长
     * @return 循环次数
     */
    private static int calculateLoopCount(long actualDuration, long expectedDuration) {
        // 向上取整：loop count = ceil(expectedDuration / actualDuration)
        // 但FFmpeg的aloop参数是循环的次数（不包括原始播放）
        // 所以如果需要播放N遍，aloop参数应该是 N-1
        int totalPlays = (int) Math.ceil((double) expectedDuration / actualDuration);
        return Math.max(1, totalPlays - 1); // 至少循环1次（aloop=1表示循环2遍）
    }

    /**
     * 生成循环过滤器字符串
     *
     * @param loopCount 循环次数（aloop参数）
     * @return FFmpeg过滤器字符串，格式: "aloop=loop=<count>"
     */
    private static String generateLoopFilter(int loopCount) {
        // 使用 aloop=loop=N,atrim=0:<duration> 的组合
        // aloop=loop=N 循环N次，然后用atrim截断到准确的长度
        // 但这里我们只返回aloop，在generateTrimFilter中处理
        return "aloop=loop=" + loopCount;
    }

    /**
     * 生成截断过滤器字符串
     *
     * @param expectedDuration 预期时长（毫秒）
     * @return FFmpeg过滤器字符串，格式: "atrim=0:<duration_seconds>"
     */
    private static String generateTrimFilter(long expectedDuration) {
        // atrim 的参数是秒，需要从毫秒转换
        double durationSeconds = expectedDuration / 1000.0;
        return "atrim=0:" + durationSeconds;
    }

    /**
     * 检查BGM是否需要调整
     *
     * @param audioTrack 音频轨道
     * @param videoDuration 视频实际时长（毫秒）
     * @return true如果需要调整，false否则
     */
    public static boolean needsAdjustment(AudioTrack audioTrack, long videoDuration) {
        return calculateAdjustment(audioTrack, videoDuration).needsAdjustment;
    }

    /**
     * 获取BGM时长调整的FFmpeg过滤器
     *
     * @param audioTrack 音频轨道
     * @param videoDuration 视频实际时长（毫秒）
     * @return FFmpeg过滤器字符串（可能为空）
     */
    public static String getAdjustmentFilter(AudioTrack audioTrack, long videoDuration) {
        return calculateAdjustment(audioTrack, videoDuration).filterSegment;
    }
}
