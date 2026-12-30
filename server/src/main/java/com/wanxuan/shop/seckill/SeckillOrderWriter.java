package com.wanxuan.shop.seckill;

import com.wanxuan.shop.address.AddressService;
import com.wanxuan.shop.common.Ids;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderItem;
import com.wanxuan.shop.order.OrderItemMapper;
import com.wanxuan.shop.order.OrderService;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 抢到以后写订单，三版共用。要在事务里调，和扣库存一起成功或一起失败 */
@Component
@RequiredArgsConstructor
public class SeckillOrderWriter {
    private final AppProps props;
    private final OrderService orderService;
    private final OrderItemMapper items;
    private final SeckillRecordMapper records;
    private final SkuMapper skus;
    private final ProductMapper products;
    private final Categories categories;
    private final AddressService addresses;

    public Order write(BuyCmd cmd, SeckillItem item) {
        Sku sku = skus.selectById(item.getSkuId());
        Product product = products.selectById(item.getProductId());
        Order order = new Order();
        order.setOrderNo(Ids.next("S"));
        order.setRequestId(cmd.token());
        order.setUserId(cmd.userId());
        order.setType(Order.SECKILL);
        order.setOriginAmount(sku.getPrice());
        order.setDiscount(sku.getPrice() - item.getPrice());
        order.setPayAmount(item.getPrice());
        // 抢到了才来查地址。几千人里只有一百个人抢得到，别人的地址不用查
        order.setReceiver(addresses.receiver(cmd.userId(), cmd.addressId()));
        order.setRemark("");
        orderService.insert(order, props.getSeckillHoldSeconds());
        items.insert(line(order.getId(), item, sku, product));

        // 一个人抢两次，第二次在这里撞上唯一索引，整个事务回滚，库存也退回去
        SeckillRecord record = new SeckillRecord();
        record.setItemId(item.getId());
        record.setUserId(cmd.userId());
        record.setOrderId(order.getId());
        record.setCreatedAt(order.getCreatedAt());
        records.insert(record);
        return order;
    }

    private OrderItem line(long orderId, SeckillItem item, Sku sku, Product product) {
        OrderItem line = new OrderItem();
        line.setOrderId(orderId);
        line.setProductId(product.getId());
        line.setSkuId(sku.getId());
        line.setTitle(product.getTitle());
        line.setSpecText(sku.getSpecText());
        line.setColor(sku.getColor());
        line.setArt(categories.art(product.getCategoryId()));
        line.setPrice(sku.getPrice());
        line.setQuantity(1);
        line.setOrigin(sku.getPrice());
        line.setDiscounts("[{\"rule\":\"秒杀\",\"amount\":" + (sku.getPrice() - item.getPrice()) + "}]");
        line.setPayAmount(item.getPrice());
        line.setRefundedQty(0);
        line.setRefunded(0);
        return line;
    }
}
