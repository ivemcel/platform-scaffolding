package com.example.platform.modules.schedulejob.launcher;

import com.example.platform.core.schedule.ScheduleManager;
import com.example.platform.modules.schedulejob.task.CleanExpireChunkFileTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 定时清理过期的文件分片任务触发器
 */
@Slf4j
@Component
public class CleanExpireFileChunkTaskLauncher implements CommandLineRunner {

    private final static String CRON = "1 0 0 * * ? ";  // 在每天的0点1分触发。
    //private final static String CRON = "0/5 * * * * ? "; // 每5s执行一次

    @Autowired
    private CleanExpireChunkFileTask task;

    @Autowired
    private ScheduleManager scheduleManager;

    @Override
    public void run(String... args) throws Exception {
        scheduleManager.startTask(task, CRON);
    }

}
