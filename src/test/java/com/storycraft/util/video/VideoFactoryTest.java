package com.storycraft.util.video;

import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.util.video.model.AudioTrack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * VideoFactory 单元测试
 *
 * @author storycraft
 * @date 2025/10/05
 */
class VideoFactoryTest {

    @TempDir
    Path tempDir;

    private static final String TEST_IMAGE_PATH = "/path/to/test/image.jpg";
    private static final String TEST_AUDIO_PATH = "/path/to/test/audio.mp3";

    @BeforeAll
    static void checkFFmpeg() {
        // 检查 FFmpeg 是否已安装
        try {
            Process process = Runtime.getRuntime().exec("ffmpeg -version");
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                System.err.println("警告: FFmpeg 未正确安装，测试可能失败");
            }
        } catch (Exception e) {
            System.err.println("警告: 无法检测 FFmpeg，测试可能失败");
        }
    }

    @Test
    void testCreateBlankVideo() throws IOException, InterruptedException {
        String outputPath = tempDir.resolve("blank_video.mp4").toString();

        String result = VideoFactory.createBlankVideo(5, outputPath);

        assertEquals(outputPath, result);
        assertTrue(new File(outputPath).exists());
        assertTrue(new File(outputPath).length() > 0);
    }

    @Test
    void testCreateBlankVideoWithInvalidDuration() {
        String outputPath = tempDir.resolve("blank_video.mp4").toString();

        assertThrows(IllegalArgumentException.class, () -> {
            VideoFactory.createBlankVideo(0, outputPath);
        });
    }

    @Test
    void testAddSingleSubtitle() throws IOException, InterruptedException {
        // 先创建一个空白视频
        String blankVideoPath = tempDir.resolve("blank_video.mp4").toString();
        VideoFactory.createBlankVideo(10, blankVideoPath);

        String outputPath = tempDir.resolve("video_with_subtitle.mp4").toString();

        String result = VideoFactory.addSingleSubtitle(
                blankVideoPath,
                "00:01",
                "00:03",
                "测试字幕",
                outputPath
        );

        assertEquals(outputPath, result);
        assertTrue(new File(outputPath).exists());
        assertTrue(new File(outputPath).length() > 0);
    }

    @Test
    void testAddSubtitleFromDO() throws IOException, InterruptedException {
        // 先创建一个空白视频
        String blankVideoPath = tempDir.resolve("blank_video.mp4").toString();
        VideoFactory.createBlankVideo(15, blankVideoPath);

        // 创建字幕列表
        List<SubtitleContentDO> subtitles = Arrays.asList(
                createSubtitleDO("00:00:01.000", "00:00:03.000", "第一条字幕"),
                createSubtitleDO("00:00:05.000", "00:00:08.000", "第二条字幕"),
                createSubtitleDO("00:00:10.000", "00:00:13.000", "第三条字幕")
        );

        String outputPath = tempDir.resolve("video_with_subtitles.mp4").toString();

        String result = VideoFactory.addSubtitle(blankVideoPath, subtitles, outputPath);

        assertEquals(outputPath, result);
        assertTrue(new File(outputPath).exists());
        assertTrue(new File(outputPath).length() > 0);
    }

    @Test
    void testAddAudioSingleTrack() throws IOException, InterruptedException {
        // 需要真实的测试文件，这里仅演示
        // String videoPath = tempDir.resolve("blank_video.mp4").toString();
        // VideoFactory.createBlankVideo(10, videoPath);
        //
        // AudioTrack track = AudioTrack.builder()
        //         .audioPath(TEST_AUDIO_PATH)
        //         .volume(0.5)
        //         .build();
        //
        // String outputPath = tempDir.resolve("video_with_audio.mp4").toString();
        // String result = VideoFactory.addAudio(videoPath, List.of(track), outputPath);
        //
        // assertTrue(new File(outputPath).exists());
    }

    @Test
    void testInsertImage() throws IOException, InterruptedException {
        // 需要真实的测试文件，这里仅演示
        // String videoPath = tempDir.resolve("blank_video.mp4").toString();
        // VideoFactory.createBlankVideo(15, videoPath);
        //
        // String outputPath = tempDir.resolve("video_with_image.mp4").toString();
        //
        // String result = VideoFactory.insertImage(
        //         videoPath,
        //         TEST_IMAGE_PATH,
        //         "00:05",
        //         "00:08",
        //         outputPath
        // );
        //
        // assertTrue(new File(outputPath).exists());
    }

    @Test
    void testInsertImageWithInvalidTime() throws IOException, InterruptedException {
        String videoPath = tempDir.resolve("blank_video.mp4").toString();
        VideoFactory.createBlankVideo(10, videoPath);

        String outputPath = tempDir.resolve("video_with_image.mp4").toString();

        // 结束时间小于开始时间
        assertThrows(IllegalArgumentException.class, () -> {
            VideoFactory.insertImage(
                    videoPath,
                    TEST_IMAGE_PATH,
                    "00:08",
                    "00:05",
                    outputPath
            );
        });
    }

    /**
     * 创建测试用的 SubtitleContentDO
     */
    private SubtitleContentDO createSubtitleDO(String startTime, String endTime, String content) {
        SubtitleContentDO subtitle = new SubtitleContentDO();
        // 将时间字符串转换为毫秒
        subtitle.setStartTime(parseTimeToMillis(startTime));
        subtitle.setEndTime(parseTimeToMillis(endTime));
        subtitle.setContent(content);
        subtitle.setScriptType(1);
        return subtitle;
    }

    /**
     * 将时间字符串转换为毫秒 (HH:MM:SS.mmm格式)
     */
    private Long parseTimeToMillis(String timeStr) {
        String[] parts = timeStr.split(":");
        int hours = Integer.parseInt(parts[0]);
        int minutes = Integer.parseInt(parts[1]);

        String[] secParts = parts[2].split("\\.");
        int seconds = Integer.parseInt(secParts[0]);
        int millis = Integer.parseInt(secParts[1]);

        return (long) hours * 3600000 + (long) minutes * 60000 + (long) seconds * 1000 + millis;
    }
}
