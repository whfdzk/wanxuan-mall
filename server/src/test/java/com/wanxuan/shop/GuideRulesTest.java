package com.wanxuan.shop;

import com.wanxuan.shop.ai.GuideIntent;
import com.wanxuan.shop.ai.GuideRules;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** 导购的假模型听得对不对，不需要数据库，也不调模型 */
class GuideRulesTest {
    private final GuideRules rules = new GuideRules();

    @Test
    void 价格中间有没有空格都认得() {
        for (String text : new String[]{"200 元以内的红色连衣裙", "200元以内的红色连衣裙", "红色连衣裙，预算200"}) {
            GuideIntent i = rules.parse(text);
            assertThat(i.getPriceMax()).as(text).isEqualTo(20000);
            assertThat(i.getColor()).isEqualTo("红色");
            assertThat(i.getCategory()).isEqualTo("连衣裙");
        }
    }

    @Test
    void 一个价格区间() {
        GuideIntent i = rules.parse("100 到 300 元的蓝牙耳机，要降噪");
        assertThat(i.getPriceMin()).isEqualTo(10000);
        assertThat(i.getPriceMax()).isEqualTo(30000);
        assertThat(i.getKeyword()).contains("降噪", "蓝牙耳机");
    }

    @Test
    void 只说场合也能猜出要什么() {
        assertThat(rules.parse("周末去露营，要买点啥").getKeyword()).contains("帐篷");
        assertThat(rules.parse("今天天气不错").getKeyword()).isNull();
    }

    @Test
    void 只说一个颜色字也认得_别的词里带的不算() {
        assertThat(rules.parse("红裙子，要卖得好的").getColor()).isEqualTo("红色");
        assertThat(rules.parse("黑裙子").getColor()).isEqualTo("黑色");
        assertThat(rules.parse("想要白T恤").getColor()).isEqualTo("白色");
        assertThat(rules.parse("红的裙子").getColor()).isEqualTo("红色");
        // 这些字说的不是颜色。认错了会按颜色去搜，搜出来一堆不相干的
        for (String text : new String[]{"切白菜的刀", "去黑头的洗面奶", "美白的面膜", "黑咖啡", "红茶叶", "装口红的包包", "口红包包"}) {
            assertThat(rules.parse(text).getColor()).as(text).isNull();
        }
    }
}
