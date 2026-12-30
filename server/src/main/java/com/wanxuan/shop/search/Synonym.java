package com.wanxuan.shop.search;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("synonym")
public class Synonym {
    private Long id;
    /** 逗号隔开，第一个是标准叫法 */
    private String words;
}
