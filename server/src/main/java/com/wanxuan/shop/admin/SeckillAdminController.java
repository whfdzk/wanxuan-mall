package com.wanxuan.shop.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.seckill.SeckillCache;
import com.wanxuan.shop.seckill.SeckillEvent;
import com.wanxuan.shop.seckill.SeckillEventMapper;
import com.wanxuan.shop.seckill.SeckillItem;
import com.wanxuan.shop.seckill.SeckillItemMapper;
import com.wanxuan.shop.seckill.SeckillPlanner;
import com.wanxuan.shop.seckill.SeckillReconciler;
import com.wanxuan.shop.seckill.SeckillService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin/seckill")
@RequiredArgsConstructor
public class SeckillAdminController {
    private final AppProps props;
    private final SeckillEventMapper events;
    private final SeckillItemMapper items;
    private final SeckillService service;
    private final SeckillPlanner planner;
    private final SeckillCache cache;
    private final SeckillReconciler reconciler;
    private final JdbcTemplate jdbc;

    public record EventReq(String name, LocalDateTime startAt, LocalDateTime endAt, List<SeckillPlanner.ItemReq> items) {
    }

    public record Second(String time, int count) {
    }

    public record Check(boolean ok, String text) {
    }

    public record Board(SeckillService.ItemView item, int total, int dbStock, Integer redisStock, int waiting, int orders, int paid, int closed,
                        List<Second> perSecond, Check check) {
    }

    @GetMapping("/events")
    public R<List<SeckillService.EventView>> list() {
        return R.ok(events.selectList(Wrappers.<SeckillEvent>lambdaQuery().orderByDesc(SeckillEvent::getStartAt).last("LIMIT 50"))
                .stream().map(e -> service.view(e, null)).toList());
    }

    @PostMapping("/events")
    public R<Long> add(@RequestBody EventReq req) {
        return R.ok(planner.create(req.name(), req.startAt(), req.endAt(), req.items()));
    }

    @DeleteMapping("/events/{id}")
    public R<Void> remove(@PathVariable long id) {
        planner.remove(id);
        return R.ok();
    }

    @GetMapping("/items/{id}/board")
    public R<Board> board(@PathVariable long id) {
        SeckillItem item = items.selectById(id);
        if (item == null) throw new BizException("没有这个秒杀商品");
        SeckillService.ItemView view = service.view(events.selectById(item.getEventId()), null).items().stream()
                .filter(v -> v.id() == id).findFirst().orElseThrow();
        boolean v3 = props.getSeckill().getVersion() == 3;
        Integer inRedis = v3 ? cache.stock(id) : null;
        int waiting = v3 ? cache.pending(id) : 0;
        // 关掉的单子已经从 seckill_record 里删了，所以这里数出来的都是有效单
        int[] n = jdbc.queryForObject("""
                SELECT COUNT(*), COALESCE(SUM(o.status <> 'UNPAID'), 0) FROM seckill_record r JOIN orders o ON o.id = r.order_id WHERE r.item_id = ?
                """, (rs, i) -> new int[]{rs.getInt(1), rs.getInt(2)}, id);
        Integer closed = jdbc.queryForObject("""
                SELECT COUNT(*) FROM orders WHERE type = 'SECKILL' AND status = 'CLOSED' AND request_id LIKE ?
                """, Integer.class, "%-" + id + "-%");
        return R.ok(new Board(view, item.getTotal(), item.getStock(), inRedis, waiting, n[0], n[1], closed == null ? 0 : closed,
                perSecond(id), check(item, inRedis, waiting, n[0])));
    }

    /** 最近一分钟里每秒下了几单 */
    private List<Second> perSecond(long id) {
        return jdbc.query("""
                SELECT DATE_FORMAT(created_at, '%H:%i:%s') t, COUNT(*) FROM seckill_record
                WHERE item_id = ? AND created_at > NOW(3) - INTERVAL 60 SECOND GROUP BY t ORDER BY t
                """, (rs, i) -> new Second(rs.getString(1), rs.getInt(2)), id);
    }

    /** 两笔账：拿出来的 = 剩下的 + 卖掉的；数据库剩的 = Redis 剩的（等着写的单子算在路上） */
    private Check check(SeckillItem item, Integer inRedis, int waiting, int orders) {
        int sum = item.getStock() + orders;
        if (sum != item.getTotal()) {
            int over = sum - item.getTotal();
            return new Check(false, over > 0 ? "多卖了 " + over + " 件：拿出来 " + item.getTotal() + " 件，剩 " + item.getStock() + " 件，却有 " + orders + " 单"
                    : "少了 " + -over + " 件：剩下的加卖掉的不够拿出来的数");
        }
        if (inRedis != null && inRedis + waiting != item.getStock()) return new Check(false, "Redis 剩 " + inRedis + " 件，数据库剩 " + item.getStock() + " 件，对不上");
        return new Check(true, "剩 " + item.getStock() + " 件 + 卖出 " + orders + " 件 = 拿出来的 " + item.getTotal() + " 件");
    }

    @PostMapping("/items/{id}/reconcile")
    public R<SeckillReconciler.Report> reconcile(@PathVariable long id) {
        return R.ok(reconciler.check(id, true));
    }
}
