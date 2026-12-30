package com.wanxuan.shop.product;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Times;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 普通库存的唯一出入口。每次变动都记一笔流水，库存对不上时能一笔一笔查回去。都要在事务里调 */
@Service
@RequiredArgsConstructor
public class StockService {
    private final SkuMapper skus;
    private final StockLogMapper logs;

    public void take(long skuId, int n, String reason, String refNo, String title) {
        if (skus.take(skuId, n) == 0) throw new BizException("“" + title + "”库存不够了");
        log(skuId, -n, reason, refNo);
    }

    public void giveBack(long skuId, int n, String reason, String refNo) {
        skus.giveBack(skuId, n);
        log(skuId, n, reason, refNo);
    }

    public void adjust(long skuId, int delta, String note) {
        if (delta == 0) throw new BizException("加减多少件要填");
        if (skus.adjust(skuId, delta) == 0) throw new BizException("库存不能减成负数");
        log(skuId, delta, "人工调整", note);
    }

    private void log(long skuId, int delta, String reason, String refNo) {
        StockLog log = new StockLog();
        log.setSkuId(skuId);
        log.setDelta(delta);
        log.setReason(reason);
        log.setRefNo(refNo == null ? "" : refNo);
        log.setCreatedAt(Times.now());
        logs.insert(log);
    }
}
