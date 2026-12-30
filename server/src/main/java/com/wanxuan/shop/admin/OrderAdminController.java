package com.wanxuan.shop.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.auth.User;
import com.wanxuan.shop.auth.UserMapper;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.PageResult;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderController;
import com.wanxuan.shop.order.OrderFlow;
import com.wanxuan.shop.order.OrderMapper;
import com.wanxuan.shop.order.OrderStatus;
import com.wanxuan.shop.order.OrderView;
import com.wanxuan.shop.order.OrderViews;
import com.wanxuan.shop.order.RefundService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class OrderAdminController {
    private final OrderMapper orders;
    private final OrderViews views;
    private final OrderFlow flow;
    private final RefundService refunds;
    private final UserMapper users;
    private final TransactionTemplate tx;

    /** 关键字是手机号或订单号 */
    @GetMapping
    public R<PageResult<OrderView>> page(@RequestParam(required = false) String keyword, @RequestParam(required = false) String status,
                                         @RequestParam(required = false) String type, @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        var query = Wrappers.<Order>lambdaQuery().eq(ProductAdminController.has(status), Order::getStatus, status)
                .eq(ProductAdminController.has(type), Order::getType, type);
        if (ProductAdminController.has(keyword)) {
            User user = users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getPhone, keyword.trim()));
            if (user != null) query.eq(Order::getUserId, user.getId());
            else query.eq(Order::getOrderNo, keyword.trim());
        }
        long total = orders.selectCount(query);
        List<Order> rows = orders.selectList(query.orderByDesc(Order::getCreatedAt).last(PageResult.limit(page, size)));
        if (rows.isEmpty()) return R.ok(new PageResult<>(total, List.of()));
        Map<Long, String> phones = users.selectByIds(rows.stream().map(Order::getUserId).distinct().toList()).stream()
                .collect(Collectors.toMap(User::getId, User::getPhone));
        return R.ok(new PageResult<>(total, views.list(rows, phones)));
    }

    private Order require(long id) {
        Order order = orders.selectById(id);
        if (order == null) throw new BizException("没有这个订单");
        return order;
    }

    @GetMapping("/{id}")
    public R<OrderView> detail(@PathVariable long id) {
        Order order = require(id);
        User user = users.selectById(order.getUserId());
        return R.ok(views.detail(order, user == null ? "" : user.getPhone(), true));
    }

    @PostMapping("/{id}/ship")
    public R<Void> ship(@PathVariable long id) {
        boolean ok = Boolean.TRUE.equals(tx.execute(s -> flow.move(id, OrderStatus.PAID, OrderStatus.SHIPPED, "已发货")));
        if (!ok) throw new BizException("只有待发货的订单能发货，刷新一下再看");
        return R.ok();
    }

    @PostMapping("/{id}/refund-preview")
    public R<RefundService.Result> preview(@PathVariable long id, @RequestBody OrderController.RefundReq req) {
        return R.ok(refunds.preview(require(id), req.items()));
    }

    @PostMapping("/{id}/refund")
    public R<RefundService.Result> refund(@PathVariable long id, @RequestBody OrderController.RefundReq req) {
        require(id);
        return R.ok(refunds.refund(id, req.items(), "管理员"));
    }
}
