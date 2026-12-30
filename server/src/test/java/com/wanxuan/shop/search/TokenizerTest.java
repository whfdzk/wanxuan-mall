package com.wanxuan.shop.search;

import com.wanxuan.shop.search.text.Tokenizer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("分词")
class TokenizerTest {
    private static Tokenizer tokenizer;

    @BeforeAll
    static void prepare() throws IOException {
        tokenizer = new Tokenizer(Samples.dictionary());
    }

    @Test
    void 按词典取最长的词() {
        assertThat(tokenizer.longest("红色连衣裙")).containsExactly("红色", "连衣裙");
        assertThat(tokenizer.longest("南麓 收腰显瘦碎花裙 雪纺")).containsExactly("南麓", "收腰", "显瘦", "碎花裙", "雪纺");
    }

    @Test
    void 建索引时长词里的短词也记上_搜索时不拆() {
        assertThat(tokenizer.all("蓝牙耳机")).containsExactlyInAnyOrder("蓝牙耳机", "耳机");
        assertThat(tokenizer.all("碎花裙")).containsExactlyInAnyOrder("碎花裙", "裙");
        assertThat(tokenizer.longest("碎花裙")).containsExactly("碎花裙");
    }

    @Test
    void 只有东西的名字才拆出最后一个字() {
        assertThat(tokenizer.all("不沾杯")).containsExactly("不沾杯");
        assertThat(tokenizer.all("保温杯")).contains("杯");
        assertThat(tokenizer.all("裤子")).containsExactlyInAnyOrder("裤子", "裤");
    }

    @Test
    void 词典外的汉字两个两个切() {
        assertThat(tokenizer.longest("鲨鱼裤")).containsExactly("鲨鱼", "裤");
        assertThat(tokenizer.longest("泡泡袖连衣裙")).containsExactly("泡泡", "泡袖", "连衣裙");
        assertThat(tokenizer.longest("猫")).containsExactly("猫");
    }

    @Test
    void 英文数字当成一串_大小写和全角不影响() {
        assertThat(tokenizer.longest("RGB机械键盘")).containsExactly("rgb", "机械键盘");
        assertThat(tokenizer.longest("Ｔ恤 iPhone15")).containsExactly("t恤", "iphone15");
        assertThat(tokenizer.longest("1.5米床 80×160")).containsExactly("1.5米床", "80x160");
        // 词典里有“10包”，但不能从“110包”中间切开
        assertThat(tokenizer.longest("110包")).containsExactly("110", "包");
    }

    @Test
    void 空的和全是标点的切不出词() {
        assertThat(tokenizer.longest("")).isEmpty();
        assertThat(tokenizer.longest(" ，！？ ")).isEmpty();
        assertThat(tokenizer.longest(null)).isEmpty();
    }
}
