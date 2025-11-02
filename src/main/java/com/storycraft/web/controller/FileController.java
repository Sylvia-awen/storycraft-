package com.storycraft.web.controller;

import com.storycraft.common.AntiHotlinkTokenGenerator;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.common.Result;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.service.FileDownloadService;
import com.storycraft.service.VoiceResourceService;
import com.storycraft.web.dto.file.UploadFileResp;
import com.storycraft.web.dto.voice.QueryVoiceListReq;
import com.storycraft.web.dto.voice.UpdateVoiceReq;
import com.storycraft.web.dto.voice.VoiceResourceResp;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文件管理控制器
 *
 * @author szzj
 * @date 2025/10/08
 */
@Slf4j
@RestController
@RequestMapping()
@AllArgsConstructor
public class FileController {

    private final FileService fileService;
    private final FileUrlGenerator fileUrlGenerator;
    private final FileDownloadService fileDownloadService;
    private final AntiHotlinkTokenGenerator tokenGenerator;

    /**
     * 文件下载（暂不验证）
     *
     * @param fileId 文件id
     * @param fileName     文件名
     * @return {@link ResponseEntity}<{@link byte[]}>
     */
    @GetMapping("/storyai/file/download")
    public ResponseEntity<byte[]> download(@RequestParam("fileId") String fileId,
                                           @RequestParam("fileName") String fileName) {

        log.info("文件下载请求 - fileId: {}, fileName: {}", fileId, fileName);

        // 直接执行下载，暂不验证token
        return fileDownloadService.downloadFile(fileId, fileName);
    }

    /**
     * 上传文件
     *
     * @param userId 用户ID
     * @param file 文件
     * @param fileName 文件名（如果是场景附件则为场景名称，否则为时间戳）
     * @return {@link Result}<{@link UploadFileResp}>
     */
    @PostMapping("/storyai/file/upload")
    public Result<UploadFileResp> uploadFile(
            @RequestParam("userId") String userId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "fileName", required = false) String fileName) {

        log.info("开始上传文件 - userId: {}, fileName: {}, size: {} bytes",
                userId, fileName != null ? fileName : file.getOriginalFilename(), file.getSize());

        try {


            String originalFilename = file.getOriginalFilename();
            String fileExtension = originalFilename != null ? originalFilename.substring(originalFilename.lastIndexOf(".")) : null;

            // 读取文件字节
            byte[] fileBytes = file.getBytes();

            // 如果未提供fileName，则使用时间戳
            String finalFileName = fileName != null ? fileName : String.valueOf(System.currentTimeMillis());

            // 上传文件
            String fileId = fileService.uploadFile(userId, fileBytes, fileExtension);

            // 构建响应
            UploadFileResp resp = new UploadFileResp();
            resp.setFileId(fileId);  // 新增:返回文件ID
            resp.setFileUrl(fileUrlGenerator.generateDownloadUrl(fileId));
            resp.setFileName(finalFileName);
            resp.setFileSize(file.getSize());

            log.info("文件上传成功 - fileId: {}, fileName: {}", fileId, finalFileName);
            return Result.success(resp);

        } catch (Exception e) {
            log.error("文件上传失败 - userId: {}, fileName: {}", userId, fileName, e);
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }


    private final VoiceResourceService voiceResourceService;

    /**
     * 更新音色资源
     * 支持更新音色名称、描述和状态(已设置/未设置)
     *
     * @param req 更新请求
     * @return {@link Result}
     */
    @PostMapping("/storyai/voice/update")
    public Result<Void> updateVoice(@RequestBody @Validated UpdateVoiceReq req) {
        log.info("更新音色资源 - voiceId: {}, voiceName: {}, status: {}",
                req.getVoiceId(), req.getVoiceName(), req.getStatus());

        voiceResourceService.updateVoiceResource(req);
        return Result.success(null);
    }

    /**
     * 查询音色列表
     * 支持按状态(已设置/未设置)和音色来源筛选
     *
     * @param req 查询请求
     * @return {@link Result}<{@link List}<{@link VoiceResourceResp}>>
     */
    @PostMapping("/storyai/voice/list")
    public Result<List<VoiceResourceResp>> queryVoiceList(@RequestBody @Validated QueryVoiceListReq req) {
        log.info("查询音色列表 - seriesId: {}, status: {}",
                req.getSeriesId(), req.getStatus());

        List<VoiceResourceResp> voiceList = voiceResourceService.queryVoiceList(req);
        return Result.success(voiceList);
    }

    /**
     * 删除音色资源
     *
     * @param voiceId 音色ID
     * @return {@link Result}
     */
    @PostMapping("/storyai/voice/delete")
    public Result<Void> deleteVoice(@RequestParam("voiceId") String voiceId) {
        log.info("删除音色资源 - voiceId: {}", voiceId);

        voiceResourceService.deleteVoiceResource(voiceId);
        return Result.success(null);
    }
}
