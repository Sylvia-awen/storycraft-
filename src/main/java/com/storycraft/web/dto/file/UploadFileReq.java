package com.storycraft.web.dto.file;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/**
 * 上传文件请求
 *
 * @author szzj
 * @date 2025/10/08
 */
@Data
public class UploadFileReq {
    /**
     * 用户ID
     */
    @NotBlank(message = "用户ID不能为空")
    private String userId;

    /**
     * 文件
     */
    @NotNull(message = "文件不能为空")
    private MultipartFile file;
}
