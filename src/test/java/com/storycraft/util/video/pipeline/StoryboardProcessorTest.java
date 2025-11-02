package com.storycraft.util.video.pipeline;//package com.storycraft.util.video.pipeline;
//
//import org.junit.jupiter.api.Test;
//
//import java.util.List;
//
//import static org.junit.jupiter.api.Assertions.*;
//
///**
// * StoryboardProcessor 时间轴处理单元测试。
// */
//public class StoryboardProcessorTest {
//
//    private final StoryboardProcessor processor = new StoryboardProcessor(null);
//
//    @Test
//    public void testBuildTimelineWithGaps() {
//        List<StoryboardClip> clips = List.of(
//                buildClip("1", 1000, 5000, StoryboardClip.MediaType.VIDEO),
//                buildClip("2", 7000, 10000, StoryboardClip.MediaType.IMAGE)
//        );
//
//        List<TimelineSegment> timeline = processor.buildTimeline(clips, 60000);
//
//        assertEquals(5, timeline.size(), "应包含首尾空白与两个素材片段");
//        assertSegment(timeline.get(0), TimelineSegment.SegmentCategory.BLANK, 0, 1000);
//        assertSegment(timeline.get(1), TimelineSegment.SegmentCategory.ORIGINAL, 1000, 5000);
//        assertEquals("1", timeline.get(1).getSourceClip().getResourceId());
//        assertSegment(timeline.get(2), TimelineSegment.SegmentCategory.BLANK, 5000, 7000);
//        assertSegment(timeline.get(3), TimelineSegment.SegmentCategory.ORIGINAL, 7000, 10000);
//        assertEquals("2", timeline.get(3).getSourceClip().getResourceId());
//        assertSegment(timeline.get(4), TimelineSegment.SegmentCategory.BLANK, 10000, 60000);
//    }
//
//    @Test
//    public void testBuildTimelineWithOverlap() {
//        List<StoryboardClip> clips = List.of(
//                buildClip("A", 1000, 10000, StoryboardClip.MediaType.VIDEO),
//                buildClip("B", 5000, 15000, StoryboardClip.MediaType.VIDEO)
//        );
//
//        List<TimelineSegment> timeline = processor.buildTimeline(clips, 20000);
//
//        assertEquals(4, timeline.size());
//        assertSegment(timeline.get(0), TimelineSegment.SegmentCategory.BLANK, 0, 1000);
//        assertSegment(timeline.get(1), TimelineSegment.SegmentCategory.ORIGINAL, 1000, 5000);
//        assertEquals("A", timeline.get(1).getSourceClip().getResourceId());
//        assertSegment(timeline.get(2), TimelineSegment.SegmentCategory.ORIGINAL, 5000, 15000);
//        assertEquals("B", timeline.get(2).getSourceClip().getResourceId());
//        assertSegment(timeline.get(3), TimelineSegment.SegmentCategory.BLANK, 15000, 20000);
//    }
//
//    @Test
//    public void testBuildTimelineWithContainmentSplit() {
//        List<StoryboardClip> clips = List.of(
//                buildClip("A", 1000, 10000, StoryboardClip.MediaType.VIDEO),
//                buildClip("B", 2000, 8000, StoryboardClip.MediaType.IMAGE)
//        );
//
//        List<TimelineSegment> timeline = processor.buildTimeline(clips, 12000);
//
//        assertEquals(5, timeline.size());
//        assertSegment(timeline.get(0), TimelineSegment.SegmentCategory.BLANK, 0, 1000);
//        assertSegment(timeline.get(1), TimelineSegment.SegmentCategory.ORIGINAL, 1000, 2000);
//        assertEquals("A", timeline.get(1).getSourceClip().getResourceId());
//        assertSegment(timeline.get(2), TimelineSegment.SegmentCategory.ORIGINAL, 2000, 8000);
//        assertEquals("B", timeline.get(2).getSourceClip().getResourceId());
//        assertSegment(timeline.get(3), TimelineSegment.SegmentCategory.ORIGINAL, 8000, 10000);
//        assertEquals("A", timeline.get(3).getSourceClip().getResourceId());
//        assertSegment(timeline.get(4), TimelineSegment.SegmentCategory.BLANK, 10000, 12000);
//    }
//
//    @Test
//    public void testBuildTimelineWithoutClips() {
//        List<TimelineSegment> timeline = processor.buildTimeline(List.of(), 5000);
//        assertTrue(timeline.isEmpty(), "无分镜时应返回空列表，由调用方补空白");
//    }
//
//    private StoryboardClip buildClip(String id, long start, long end, StoryboardClip.MediaType type) {
//        return StoryboardClip.builder()
//                .resourceId(id)
//                .mediaType(type)
//                .startTime(start)
//                .endTime(end)
//                .order(0)
//                .build();
//    }
//
//    private void assertSegment(TimelineSegment segment, TimelineSegment.SegmentCategory category,
//                               long expectedStart, long expectedEnd) {
//        assertEquals(category, segment.getCategory());
//        assertEquals(expectedStart, segment.getStartTime());
//        assertEquals(expectedEnd, segment.getEndTime());
//    }
//}
