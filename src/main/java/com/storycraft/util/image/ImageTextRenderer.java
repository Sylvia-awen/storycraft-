package com.storycraft.util.image;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import lombok.extern.slf4j.Slf4j;

/**
 * 图片文字绘制工具
 * 用于在图片上绘制试题信息（标题和选项）
 *
 * @author szzj
 * @date 2025/10/19
 */
@Slf4j
public class ImageTextRenderer {

    // 文字颜色配置
    private static final Color TITLE_COLOR = Color.WHITE;
    private static final Color OPTION_COLOR = Color.WHITE;
    private static final Color BACKGROUND_COLOR = new Color(0, 0, 0, 180); // 半透明黑色背景

    // 字体大小配置
    private static final int TITLE_FONT_SIZE = 72;      // 调整为72，留出更多选项空间
    private static final int OPTION_FONT_SIZE = 56;     // 调整为56
    private static final int OPTION_LABEL_FONT_SIZE = 48; // 调整为48

    // 间距配置
    private static final int PADDING = 30;              // 减少padding
    private static final int LINE_SPACING = 16;         // 减少行间距
    private static final int OPTION_SPACING = 12;       // 减少选项前间距
    private static final int OPTION_LABEL_WIDTH = 80;   // 减少标签宽度

    /**
     * 在图片上绘制试题信息
     *
     * @param imageBytes 原始图片字节数组（可为null，则生成新的空白图片）
     * @param title 试题标题
     * @param options 选项列表
     * @return 绘制后的图片字节数组
     * @throws IOException 如果图片处理失败
     */
    public static byte[] renderQuestionOnImage(byte[] imageBytes, String title, List<String> options)
            throws IOException {
        try {
            BufferedImage originalImage;

            // 1. 读取或生成原始图片
            if (imageBytes == null || imageBytes.length == 0) {
                // 如果没有原始图片，生成1920x1080的空白图片
                originalImage = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
                Graphics2D g2d = originalImage.createGraphics();
                g2d.setColor(Color.BLACK); // 黑色背景
                g2d.fillRect(0, 0, originalImage.getWidth(), originalImage.getHeight());
                g2d.dispose();
                log.info("生成新的空白图片 - 尺寸: {}x{}", originalImage.getWidth(), originalImage.getHeight());
            } else {
                originalImage = ImageIO.read(new ByteArrayInputStream(imageBytes));
                if (originalImage == null) {
                    throw new IOException("无法读取图片");
                }
            }

            // 2. 创建绘制用的图片（ARGB支持透明度）
            BufferedImage resultImage = new BufferedImage(
                    originalImage.getWidth(),
                    originalImage.getHeight(),
                    BufferedImage.TYPE_INT_ARGB
            );

            // 3. 绘制原始图片
            Graphics2D g2d = resultImage.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.drawImage(originalImage, 0, 0, null);

            // 4. 绘制试题信息
            drawQuestion(g2d, resultImage.getWidth(), resultImage.getHeight(), title, options);

            g2d.dispose();

            // 5. 将图片转换为字节数组
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            // 使用 PNG 替代 JPEG（PNG 编码器在所有 Java 运行时都可用）
            boolean writeSuccess = ImageIO.write(resultImage, "png", baos);

            if (!writeSuccess) {
                log.error("PNG 编码失败 - 可能没有 PNG 编码器（极其罕见）");
                throw new IOException("无法使用 PNG 编码器编码图片，请检查 ImageIO 配置");
            }

            byte[] resultImageBytes = baos.toByteArray();

            if (resultImageBytes.length == 0) {
                log.error("图片序列化失败 - 返回的字节数组为空");
                throw new IOException("图片序列化失败，返回的字节数组为空");
            }

            log.info("图片绘制成功 - 尺寸: {}x{}, 标题: {}, 选项数: {}, 文件大小: {} bytes",
                    resultImage.getWidth(), resultImage.getHeight(), title, options.size(), resultImageBytes.length);

            return resultImageBytes;
        } catch (IOException e) {
            log.error("图片处理失败", e);
            throw e;
        }
    }

    /**
     * 在图片上绘制试题内容（标题和选项居中显示）
     */
    private static void drawQuestion(Graphics2D g2d, int width, int height, String title, List<String> options) {
        // 计算内容区域（从底部向上）
        // 增加到50%以容纳标题和选项
        int contentHeight = (int)(height * 0.5); // 试题内容占用图片下方1/2
        int contentStartY = height - contentHeight;

        log.debug("=== 试题绘制布局 ===");
        log.debug("图片尺寸: {}x{}", width, height);
        log.debug("内容区域: Y={}, 高度={} ({}%)", contentStartY, contentHeight, 50);

        // 1. 绘制半透明背景
        g2d.setColor(BACKGROUND_COLOR);
        g2d.fillRect(0, contentStartY, width, contentHeight);

        // 2. 设置字体
        Font titleFont = new Font("SimHei", Font.BOLD, TITLE_FONT_SIZE);
        Font optionLabelFont = new Font("SimHei", Font.BOLD, OPTION_LABEL_FONT_SIZE);
        Font optionFont = new Font("SimHei", Font.PLAIN, OPTION_FONT_SIZE);

        // 3. 绘制标题（居中）
        g2d.setColor(TITLE_COLOR);
        g2d.setFont(titleFont);
        FontMetrics titleMetrics = g2d.getFontMetrics();

        int currentY = contentStartY + PADDING + titleMetrics.getAscent();

        log.debug("标题字体高度: {}, PADDING: {}, 初始 currentY: {}", titleMetrics.getHeight(), PADDING, currentY);

        // 标题换行处理
        int maxTitleWidth = width - 2 * PADDING;
        String[] titleLines = wrapText(title, g2d, maxTitleWidth, titleFont);
        log.debug("标题行数: {}", titleLines.length);

        // 计算标题的左边界（用于对齐选项）
        // 找最长的标题行，其起始位置就是选项的对齐位置
        int titleLeftX = 0;
        int maxTitleLineWidth = 0;
        for (String line : titleLines) {
            int textWidth = titleMetrics.stringWidth(line);
            if (textWidth > maxTitleLineWidth) {
                maxTitleLineWidth = textWidth;
                titleLeftX = (width - textWidth) / 2; // 更新为最长行的起始位置
            }
        }

        // 绘制标题
        currentY = contentStartY + PADDING + titleMetrics.getAscent();
        for (String line : titleLines) {
            // 计算文字宽度并居中
            int textWidth = titleMetrics.stringWidth(line);
            int textX = (width - textWidth) / 2; // 水平居中
            g2d.drawString(line, textX, currentY);
            currentY += titleMetrics.getHeight() + LINE_SPACING;
        }

        log.debug("标题绘制完成，当前 currentY: {}, 标题左边界 X: {}", currentY, titleLeftX);

        // 4. 绘制选项（左对齐，与标题保持一致）
        currentY += OPTION_SPACING;
        g2d.setFont(optionFont);
        FontMetrics optionMetrics = g2d.getFontMetrics();

        // 计算标签宽度（用于所有选项）
        g2d.setFont(optionLabelFont);
        FontMetrics labelMetrics = g2d.getFontMetrics();
        int labelWidth = labelMetrics.stringWidth("A") + 20; // A + 间隔

        // 计算可用宽度（为了让选项不超出边界）
        int availableTextWidth = width - 2 * PADDING - labelWidth;

        log.debug("选项区域 - currentY: {}, optionMetrics.getHeight: {}, height-PADDING: {}",
                currentY, optionMetrics.getHeight(), height - PADDING);
        log.debug("选项总数: {}", options.size());

        char optionLabel = 'A';
        int optionsDrawn = 0;
        for (String option : options) {
            if (currentY + optionMetrics.getHeight() > height - PADDING) {
                log.warn("空间不足，跳过选项 {} - currentY={}, 需要的高度={}, 可用高度={}",
                        optionLabel, currentY, optionMetrics.getHeight(), height - PADDING - currentY);
                break; // 超过可用空间，停止绘制
            }

            g2d.setFont(optionFont);
            String[] optionLines = wrapText(option, g2d, availableTextWidth, optionFont);

            // 检查选项是否会超出边界
            int linesNeeded = optionLines.length;
            int heightNeeded = linesNeeded * (optionMetrics.getHeight() + LINE_SPACING);
            if (currentY + heightNeeded > height - PADDING) {
                log.warn("选项行数过多，无法显示 {} - 需要高度={}, 可用高度={}",
                        optionLabel, heightNeeded, height - PADDING - currentY);
                break; // 即使第一行能显示，但整个选项也会超出边界，跳过
            }

            // 选项与标题左边界对齐
            int labelX = titleLeftX;
            int textX = labelX + labelWidth;

            // 绘制选项标签（A、B、C、D、E）
            g2d.setColor(TITLE_COLOR);
            g2d.setFont(optionLabelFont);
            g2d.drawString(String.valueOf(optionLabel), labelX, currentY);

            // 绘制选项内容
            g2d.setColor(OPTION_COLOR);
            g2d.setFont(optionFont);

            for (String line : optionLines) {
                g2d.drawString(line, textX, currentY);
                currentY += optionMetrics.getHeight() + LINE_SPACING;
            }

            optionsDrawn++;
            optionLabel++;
        }

        log.debug("选项绘制完成 - 已绘制: {}/{}", optionsDrawn, options.size());
    }

    /**
     * 文字换行处理
     *
     * @param text 文本
     * @param g2d Graphics2D对象
     * @param maxWidth 最大宽度
     * @param font 字体
     * @return 换行后的文本行数组
     */
    private static String[] wrapText(String text, Graphics2D g2d, int maxWidth, Font font) {
        FontMetrics metrics = g2d.getFontMetrics(font);
        List<String> lines = new java.util.ArrayList<>();

        // 处理中文和英文混合的换行
        StringBuilder currentLine = new StringBuilder();
        for (char c : text.toCharArray()) {
            currentLine.append(c);
            String line = currentLine.toString();

            if (metrics.stringWidth(line) > maxWidth) {
                // 当前行超过最大宽度，将最后一个字符移到下一行
                if (currentLine.length() > 1) {
                    lines.add(currentLine.substring(0, currentLine.length() - 1));
                    currentLine = new StringBuilder().append(c);
                } else {
                    // 单个字符超过最大宽度，仍然添加
                    lines.add(String.valueOf(c));
                    currentLine = new StringBuilder();
                }
            }
        }

        if (currentLine.length() > 0) {
            lines.add(currentLine.toString());
        }

        return lines.toArray(new String[0]);
    }
}
