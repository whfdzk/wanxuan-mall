package com.wanxuan.shop.search;

import com.wanxuan.shop.price.Offer;
import com.wanxuan.shop.price.Promotions;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.search.query.ShopView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 打折价问活动模块，类目名问类目模块 */
@Component
@RequiredArgsConstructor
class LiveShopView implements ShopView {
    private final Promotions promotions;
    private final Categories categories;

    /** 逛一个大类目要算几万件的价，多数商品没有打折，先挡掉这些，剩下的再细算 */
    @Override
    public int finalPrice(long productId, int categoryId, int price) {
        for (Promotions.Item item : promotions.active()) {
            if (item.offer() instanceof Offer.Discount && item.offer().scope().covers(productId, categoryId)) {
                return promotions.priceAfterDiscount(productId, categoryId, price);
            }
        }
        return price;
    }

    @Override
    public String categoryName(int categoryId) {
        return categories.name(categoryId);
    }
}
