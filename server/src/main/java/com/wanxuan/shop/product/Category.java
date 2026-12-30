package com.wanxuan.shop.product;

import lombok.Data;

@Data
public class Category {
    private Long id;
    private Long parentId;
    private String name;
    private String art;
    private Integer sort;
}
