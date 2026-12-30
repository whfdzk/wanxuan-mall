package com.wanxuan.shop.auth;

import lombok.Data;

@Data
public class User {
    private Long id;
    private String phone;
    private String passwordHash;
    private String nickname;
    private String role;
}
