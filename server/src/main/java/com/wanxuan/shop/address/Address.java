package com.wanxuan.shop.address;

import lombok.Data;

@Data
public class Address {
    private Long id;
    private Long userId;
    private String name;
    private String phone;
    private String detail;
    private Boolean isDefault;
}
