package com.wanxuan.shop.bench;

import com.wanxuan.shop.admin.VersionController;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.config.SqlCounter;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 给 bench 目录里的实测脚本用的接口。只有 app.bench-enabled=true 才打得开，拦截器里挡着 */
@RestController
@RequestMapping("/api/bench")
@RequiredArgsConstructor
public class BenchController {
    private final AppProps props;
    private final BenchData data;
    private final PriceBench price;
    private final SqlCounter sql;

    public record Settings(Map<String, Integer> versions, Integer holdSeconds, Integer seckillHoldSeconds, Integer scanSeconds) {
    }

    public record UsersReq(int count) {
    }

    public record SeckillReq(int total) {
    }

    @PostMapping("/settings")
    public R<Void> settings(@RequestBody Settings s) {
        if (s.versions() != null) s.versions().forEach((k, v) -> VersionController.find(props, k).setVersion(v));
        if (s.holdSeconds() != null) props.setHoldSeconds(s.holdSeconds());
        if (s.seckillHoldSeconds() != null) props.setSeckillHoldSeconds(s.seckillHoldSeconds());
        if (s.scanSeconds() != null) props.setScanSeconds(s.scanSeconds());
        return R.ok();
    }

    @PostMapping("/users")
    public R<List<BenchData.BenchUser>> users(@RequestBody UsersReq req) {
        return R.ok(data.users(req.count()));
    }

    /** 造一件专用的商品放进一场正在进行的秒杀 */
    @PostMapping("/seckill")
    public R<BenchData.BenchItem> seckill(@RequestBody SeckillReq req) {
        return R.ok(data.seckill(req.total()));
    }

    /** 造一件专用的普通商品 */
    @PostMapping("/product")
    public R<BenchData.BenchItem> product(@RequestBody SeckillReq req) {
        return R.ok(data.product(req.total()));
    }

    @GetMapping("/seckill/{itemId}/report")
    public R<Map<String, Object>> seckillReport(@PathVariable long itemId) {
        return R.ok(data.seckillReport(itemId));
    }

    /** 某个规格：拿出来多少、剩多少、有效订单占了多少、关单晚了多久、付了钱却被关掉的有几单 */
    @GetMapping("/sku/{skuId}/report")
    public R<Map<String, Object>> skuReport(@PathVariable long skuId) {
        return R.ok(data.skuReport(skuId));
    }

    /** 模拟程序挂在两步中间：把 Redis 里的数改错，看对账能不能补回来 */
    @PostMapping("/seckill/{itemId}/break")
    public R<Void> breakStock(@PathVariable long itemId, @RequestParam int stock) {
        data.breakStock(itemId, stock);
        return R.ok();
    }

    @GetMapping("/price")
    public R<PriceBench.Report> price(@RequestParam(defaultValue = "10000") int count) {
        return R.ok(price.run(count));
    }

    @PostMapping("/cleanup")
    public R<Void> cleanup() {
        data.cleanup();
        return R.ok();
    }

    @GetMapping("/counters")
    public R<Map<String, Long>> counters() {
        return R.ok(Map.of("sqlReads", sql.reads(), "sqlWrites", sql.writes()));
    }

    @PostMapping("/counters/reset")
    public R<Void> reset() {
        sql.reset();
        return R.ok();
    }
}
