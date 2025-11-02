package com.storycraft.web.dto.storyboard;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 试题信息（用于特殊分镜）
 *
 * @author szzj
 * @date 2025/10/19
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionInfo {
    /**
     * 试题标题
     */
    @NotBlank(message = "试题标题不能为空")
    private String title;

    /**
     * 选项列表（1-5个选项）
     */
    @NotEmpty(message = "选项不能为空")
    private List<String> options;
}
