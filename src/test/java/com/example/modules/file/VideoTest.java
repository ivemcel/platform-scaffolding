package com.example.modules.file;

import com.example.platform.PlatformApplication;
import com.example.platform.core.utils.FFmpegUtil;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;


@RunWith(SpringJUnit4ClassRunner.class)
@SpringBootTest(classes = PlatformApplication.class)
@Transactional
public class VideoTest {


    /**
     * 将视频文件转换为.ts格式，并生成.m3u8索引文件和切片文件。
     * 实现视频的分段加载和流式播放：将视频分成多个小的.ts切片文件后，可以实现视频的逐段加载。当用户开始播放视频时，只需要加载当前需要播放的切片文件。
     * 通过生成.m3u8索引文件，可以实现多码率适配，即根据用户设备和网络状况自动选择合适的视频码率进行播放。
     */
    @Test
    public void cutFile4Video() {
        String fileId = "1001";
        String videoFilePath = "/Users/ivem/Desktop/testfile/oceans.mp4";
        //创建同名切片目录
        File tsFolder = new File(videoFilePath.substring(0, videoFilePath.lastIndexOf(".")));
        System.out.println("-----------------tsFolder--------" + tsFolder);
        if (!tsFolder.exists()) {
            tsFolder.mkdirs();
        }
        //调用FFMPEG命令，注意上传视频的编码格式必须是h264，否则不能转换成ts文件
        /**
         * -y 表示在运行时不会询问用户是否确认执行操作，而是直接执行。通常在批处理操作中使用，以避免用户输入确认信息。
         * -i 用于指定输入文件的路径。%s 是一个占位符，将会在实际执行命令时被替换为具体的视频文件路径。
         * -vcodec 用于指定视频编解码器。copy 表示直接复制视频流，不进行重新编码。
         * -acodec 用于指定音频编解码器。copy 表示直接复制音频流，不进行重新编码。
         * -vbsf 用于指定视频比特流滤镜。h264_mp4toannexb 表示使用 H.264 视频编码格式，并将其转换为 MPEG-2 Transport Stream（TS）格式的 Annex B 形式。这个操作通常用于将 MP4 格式的视频转换为 MPEG-TS 格式，以便于在流媒体服务器上进行分发和播放。
         */
        final String CMD_TRANSFER_2TS = "/opt/homebrew/bin/ffmpeg -y -i %s  -vcodec copy -acodec copy -bsf h264_mp4toannexb %s";
        final String CMD_CUT_TS = "/opt/homebrew/bin/ffmpeg -i %s -c copy -map 0 -f segment -segment_list %s -segment_time 30 %s/%s_%%4d.ts";

        String tsPath = tsFolder + "/" + "index.ts";
        //生成.ts
        String cmd = String.format(CMD_TRANSFER_2TS, videoFilePath, tsPath);
        System.out.println("-----------------生成.ts cmd-----------" + cmd);
        FFmpegUtil.executeCommand(cmd, true);

        //生成索引文件.m3u8 和切片.ts
        cmd = String.format(CMD_CUT_TS, tsPath, tsFolder.getPath() + "/" + "index.m3u8", tsFolder.getPath(), fileId);
        System.out.println("-----------------生成.m3u8和.ts cmd-----------" + cmd);
        FFmpegUtil.executeCommand(cmd, true);

        //删除index.ts
        //new File(tsPath).delete();
    }

}
