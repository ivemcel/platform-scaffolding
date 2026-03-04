package com.example.platform.modules.file.controller;

import cn.hutool.core.util.StrUtil;
import io.swagger.annotations.Api;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;


@RestController
@Validated
@Api(tags = "视频模块")
public class VideoController {

    @GetMapping("/video/download")
    public void download(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.reset();
        File file = new File("/Users/ivem/Desktop/testfile/oceans.mp4");
        long fileLength = file.length();
        // 随机读文件
        RandomAccessFile randomAccessFile = new RandomAccessFile(String.valueOf(file), "r");

        //获取从那个字节开始读取文件
        String rangeString = request.getHeader("Range");
        long range=0;
        if (StrUtil.isNotBlank(rangeString)) {
            range = Long.valueOf(rangeString.substring(rangeString.indexOf("=") + 1, rangeString.indexOf("-")));
        }
        System.out.println("range: " + range);

        //获取响应的输出流
        OutputStream outputStream = response.getOutputStream();
        //设置内容类型
        response.setHeader("Content-Type", "video/mp4");
        //返回码需要为206，代表只处理了部分请求，响应了部分数据
        response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);

        // 移动访问指针到指定位置
        randomAccessFile.seek(range);
        // 每次请求只返回1MB的视频流
        byte[] bytes = new byte[1024 * 1024 * 3];
        int len = randomAccessFile.read(bytes);
        //设置此次相应返回的数据长度
        response.setContentLength(len);
        //设置此次相应返回的数据范围
        response.setHeader("Content-Range", "bytes "+range+"-"+(fileLength-1)+"/"+fileLength);
        // 将这1MB的视频流响应给客户端
        outputStream.write(bytes, 0, len);
        outputStream.close();
        randomAccessFile.close();
        //返回数据区间:【0-1048576】
        System.out.println("返回数据区间:【"+range+"-"+(range+len)+"】");
    }

    @GetMapping("/video/play")
    public void play(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.reset();
        File file = new File("/Users/ivem/Desktop/testfile/dp.mp4");
        long fileLength = file.length();

        // 获取请求范围
        String rangeString = request.getHeader("Range");
        long rangeStart = 0;
        long rangeEnd = fileLength - 1;

        if (rangeString != null && rangeString.startsWith("bytes=")) {
            String[] range = rangeString.substring(6).split("-");
            rangeStart = Long.parseLong(range[0]);
            if (range.length > 1) {
                rangeEnd = Long.parseLong(range[1]);
            }
        }

        long contentLength = rangeEnd - rangeStart + 1;

        // 设置响应头
        response.setHeader("Content-Type", "video/mp4");
        response.setHeader("Content-Length", String.valueOf(contentLength));
        response.setHeader("Content-Range", "bytes ");
        response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);

        // 读取视频片段并写入响应
        try (RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
             ServletOutputStream outputStream = response.getOutputStream()) {
            byte[] buffer = new byte[1024 * 1024 * 3]; // 8KB buffer
            randomAccessFile.seek(rangeStart);
            long bytesRemaining = contentLength;

            while (bytesRemaining > 0) {
                System.out.println("-----------bytesRemaining----------" + bytesRemaining);
                int bytesRead = randomAccessFile.read(buffer, 0, (int) Math.min(buffer.length, bytesRemaining));
                if (bytesRead == -1) {
                    break;
                }
                outputStream.write(buffer, 0, bytesRead);
                bytesRemaining -= bytesRead;
            }
            outputStream.flush();
        }
    }



}
