package com.example.farm.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserVO {
    private Integer id;
    private String username;
    private String name;
    private String phone;
    private String role;
    private String avatar;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime lastLoginTime;
}
