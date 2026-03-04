package com.example.platform.core.lock.core;

/**
 * 锁相关公用常量类
 */
public interface LockConstant {

    /**
     * 公用lock的名称
     */
    String R_PAN_LOCK = "digital-drive-lock;";

    /**
     * 公用lock的path
     * 主要针对zk等节点型软件
     */
    String R_PAN_LOCK_PATH = "/digital-drive-lock";

}
