package com.wanxuan.shop.cart;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.price.Promotions;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 购物车只记“哪个规格、几件”，名字和价格每次现查，店主改了价这里马上跟着变 */
@Service
@RequiredArgsConstructor
public class CartService {
    private final CartMapper cart;
    private final SkuMapper skus;
    private final ProductMapper products;
    private final Categories categories;
    private final Promotions promotions;

    public record View(long id, long skuId, long productId, String title, String specText, String art, String color, int price,
                       int finalPrice, int quantity, int stock, boolean checked, boolean valid) {
    }

    public List<View> list(long userId) {
        List<CartItem> rows = cart.selectList(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getUserId, userId).orderByDesc(CartItem::getId));
        if (rows.isEmpty()) return List.of();
        Map<Long, Sku> skuById = skus.selectByIds(rows.stream().map(CartItem::getSkuId).toList()).stream().collect(Collectors.toMap(Sku::getId, s -> s));
        Map<Long, Product> productById = products.selectByIds(skuById.values().stream().map(Sku::getProductId).distinct().toList())
                .stream().collect(Collectors.toMap(Product::getId, p -> p));
        return rows.stream().filter(r -> skuById.containsKey(r.getSkuId())).map(r -> {
            Sku s = skuById.get(r.getSkuId());
            Product p = productById.get(s.getProductId());
            boolean valid = "ON".equals(s.getStatus()) && "ON".equals(p.getStatus()) && s.getStock() > 0;
            return new View(r.getId(), s.getId(), p.getId(), p.getTitle(), s.getSpecText(), categories.art(p.getCategoryId()), s.getColor(),
                    s.getPrice(), promotions.priceAfterDiscount(p.getId(), p.getCategoryId(), s.getPrice()), r.getQuantity(), s.getStock(),
                    r.getChecked() && valid, valid);
        }).toList();
    }

    public void add(long userId, long skuId, int quantity) {
        Sku sku = skus.selectById(skuId);
        if (sku == null || !"ON".equals(sku.getStatus())) throw new BizException("这个规格已经下架了");
        if (quantity < 1 || quantity > 99) throw new BizException("一次可以加 1 到 99 件");
        if (sku.getStock() < quantity) throw new BizException("库存只剩 " + sku.getStock() + " 件了");
        if (cart.selectCount(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getUserId, userId)) >= 100) throw new BizException("购物车满了，先清一清");
        cart.add(userId, skuId, quantity);
    }

    public void update(long userId, long id, Integer quantity, Boolean checked) {
        if (quantity != null && (quantity < 1 || quantity > 99)) throw new BizException("数量要在 1 到 99 之间");
        if (quantity == null && checked == null) return;
        cart.update(Wrappers.<CartItem>lambdaUpdate().eq(CartItem::getId, id).eq(CartItem::getUserId, userId)
                .set(quantity != null, CartItem::getQuantity, quantity).set(checked != null, CartItem::getChecked, checked));
    }

    public void checkAll(long userId, boolean checked) {
        cart.update(Wrappers.<CartItem>lambdaUpdate().eq(CartItem::getUserId, userId).set(CartItem::getChecked, checked));
    }

    public void remove(long userId, List<Long> ids) {
        if (!ids.isEmpty()) cart.delete(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getUserId, userId).in(CartItem::getId, ids));
    }

    /** 下单以后把买掉的从车里拿走 */
    public void removeSkus(long userId, List<Long> skuIds) {
        cart.delete(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getUserId, userId).in(CartItem::getSkuId, skuIds));
    }
}
