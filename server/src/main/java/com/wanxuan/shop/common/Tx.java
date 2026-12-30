package com.wanxuan.shop.common;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public final class Tx {
    private Tx() {
    }

    /**
     * 事务提交以后再做。改缓存、发消息都要等提交：
     * 提交前就做，万一后面回滚，别人就看到了一件没发生过的事。
     */
    public static void afterCommit(Runnable task) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            task.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                task.run();
            }
        });
    }
}
