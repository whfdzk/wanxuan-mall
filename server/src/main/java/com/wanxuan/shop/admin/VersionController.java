package com.wanxuan.shop.admin;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.config.AppProps;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 版本开关：讲课时当场切换，不用改配置重启 */
@RestController
@RequestMapping("/api/admin/versions")
@RequiredArgsConstructor
public class VersionController {
    private final AppProps props;

    public record VersionView(String module, String name, int version, List<String> titles) {
    }

    public record VersionReq(String module, int version) {
    }

    @GetMapping
    public R<List<VersionView>> list() {
        return R.ok(List.of(
                view("seckill", "秒杀防超卖", "先查库存再减（会超卖）", "一条语句带条件减", "Redis 先扣，排队下单，对不上能补"),
                view("search", "商品搜索", "标题模糊查询", "自己分词，建倒排索引", "同义词、筛选计数、相关度加销量打分"),
                view("spec", "规格和价格", "每种规格当一个商品", "价格库存挂在规格上，老订单跟着变", "下单时抄一份，改规格不影响老订单"),
                view("price", "优惠计算", "一堆判断，用小数算钱", "每种优惠一个规则，按分算", "每笔优惠分到每件，退款能还原"),
                view("order", "订单和超时关单", "定时扫整张订单表", "下单时发延迟消息，到点来关", "只能走规定的路，再加慢扫兜底")));
    }

    private VersionView view(String module, String name, String... titles) {
        return new VersionView(module, name, find(props, module).getVersion(), List.of(titles));
    }

    @PutMapping
    public R<Void> update(@RequestBody VersionReq req) {
        if (req.version() < 1 || req.version() > 3) throw new BizException("只有第 1、2、3 版");
        find(props, req.module()).setVersion(req.version());
        return R.ok();
    }

    public static AppProps.Module find(AppProps props, String module) {
        return switch (String.valueOf(module)) {
            case "seckill" -> props.getSeckill();
            case "search" -> props.getSearch();
            case "spec" -> props.getSpec();
            case "price" -> props.getPrice();
            case "order" -> props.getOrder();
            default -> throw new BizException("没有这个模块");
        };
    }
}
