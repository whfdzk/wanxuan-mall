package com.wanxuan.shop.search.query;

import java.util.List;

/**
 * 搜索词里的一个词，以及能替它的几种写法。
 *
 * @param choices 第一个是它自己，后面是同义词，命中哪个都算
 * @param noun    是不是东西的名字。放宽条件时形容词可以丢，东西不能换
 */
public record QueryWord(String text, List<Choice> choices, boolean noun) {
    /**
     * @param terms  这种写法在索引里是哪几个词。多半就一个；后来加的同义词，索引里可能是切开的，要都有才算命中
     * @param weight 自己是 1，同义词低一点，让写得一模一样的排前面
     */
    public record Choice(String text, List<String> terms, float weight) {
    }
}
