package com.wanxuan.shop.order;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.PageResult;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.price.PriceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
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

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService service;
    private final OrderMapper orders;
    private final OrderViews views;
    private final OrderCloser closer;
    private final OrderFlow flow;
    private final RefundService refunds;
    private final TransactionTemplate tx;

    public record CreateReq(@NotBlank(message = "缺少 requestId") @Size(max = 40, message = "requestId 太长") String requestId,
                            @NotEmpty(message = "还没有选商品") List<PriceService.Want> items, Long userCouponId, long addressId,
                            @Size(max = 100, message = "备注最多 100 个字") String remark, boolean fromCart, Integer payAmount) {
    }

    public record Created(long orderId, int pay) {
    }

    public record RefundReq(List<RefundService.Want> items) {
    }

    @PostMapping
    public R<Created> create(@RequestBody @Valid CreateReq req) {
        Order order = service.create(new OrderService.CreateCmd(Login.userId(), req.requestId(), req.items(), req.userCouponId(),
                req.addressId(), req.remark(), req.fromCart(), req.payAmount()));
        return R.ok(new Created(order.getId(), order.getPayAmount()));
    }

    @GetMapping
    public R<PageResult<OrderView>> page(@RequestParam(required = false) String status, @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        var query = Wrappers.<Order>lambdaQuery().eq(Order::getUserId, Login.userId())
                .eq(status != null && !status.isBlank(), Order::getStatus, status);
        long total = orders.selectCount(query);
        return R.ok(new PageResult<>(total, views.list(orders.selectList(query.orderByDesc(Order::getId)
                .last(PageResult.limit(page, size))), Map.of())));
    }

    @GetMapping("/{id}")
    public R<OrderView> detail(@PathVariable long id) {
        return R.ok(views.detail(mine(id), null, false));
    }

    private Order mine(long id) {
        Order order = orders.selectById(id);
        // 别人的订单也说“没有”，不告诉他这个编号存在
        if (order == null || order.getUserId() != Login.userId()) throw new BizException("没有这个订单");
        return order;
    }

    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable long id) {
        mine(id);
        if (!closer.closeIfUnpaid(id, "自己取消")) throw new BizException("订单状态变了，刷新一下再看");
        return R.ok();
    }

    @PostMapping("/{id}/confirm")
    public R<Void> confirm(@PathVariable long id) {
        mine(id);
        boolean ok = Boolean.TRUE.equals(tx.execute(s -> flow.move(id, OrderStatus.SHIPPED, OrderStatus.DONE, "确认收货")));
        if (!ok) throw new BizException("订单状态变了，刷新一下再看");
        return R.ok();
    }

    @PostMapping("/{id}/refund-preview")
    public R<RefundService.Result> preview(@PathVariable long id, @RequestBody RefundReq req) {
        return R.ok(refunds.preview(mine(id), req.items()));
    }

    @PostMapping("/{id}/refund")
    public R<RefundService.Result> refund(@PathVariable long id, @RequestBody RefundReq req) {
        mine(id);
        return R.ok(refunds.refund(id, req.items(), "用户"));
    }
}
