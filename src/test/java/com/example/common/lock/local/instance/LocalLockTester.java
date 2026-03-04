package com.example.common.lock.local.instance;

import com.example.platform.core.lock.core.annotation.Lock;
import org.springframework.stereotype.Component;

/**
 * lock实测实例
 */
@Component
public class LocalLockTester {

    @Lock(name = "test", keys = "#name", expireSecond = 10L)
    public String testLock(String name) {
        System.out.println(Thread.currentThread().getName() + " get the lock.");
        String result = "hello " + name;
        System.out.println(Thread.currentThread().getName() + " release the lock.");
        return result;
    }

}
