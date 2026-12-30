package com.wanxuan.shop.search.bench;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.search.SearchQuery;
import com.wanxuan.shop.search.SearchResult;
import com.wanxuan.shop.search.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** 搜索的实测接口，给 bench/2-search.mjs 用。没打开实测开关时，拦截器会当它不存在 */
@RestController
@RequestMapping("/api/bench/search")
@RequiredArgsConstructor
public class SearchBenchController {
    private static final int MAX_BIG = 1_000_000;

    private final SearchService search;
    private final BigTable table;
    private final AppProps props;
    private volatile BigIndex big;

    public record Case(String q, Want want) {
    }

    public record JudgeForm(int version, List<Case> cases) {
    }

    public record SpeedForm(int version, List<String> queries) {
    }

    public record BigForm(int version, int count) {
    }

    /** 准不准：每个词都把全部结果拿回来，和“什么算对”比 */
    @PostMapping("/judge")
    public R<List<Judge.Score>> judge(@RequestBody JudgeForm form) {
        var all = search.allDocs();
        List<Judge.Score> scores = new ArrayList<>();
        for (Case c : form.cases()) {
            SearchResult result = search.search(form.version(), SearchQuery.of(c.q(), Math.max(all.size(), 1)));
            scores.add(Judge.score(c.q(), c.want(), result, all));
        }
        return R.ok(scores);
    }

    /** 多快：一个接一个地搜，返回每次几毫秒。在后端里量，不算网络和拼商品卡片的时间 */
    @PostMapping("/speed")
    public R<List<Double>> speed(@RequestBody SpeedForm form) {
        return R.ok(times(form.queries(), q -> search.search(form.version(), SearchQuery.of(q, 20))));
    }

    /** 建一份大索引。同一时间只留一份，免得内存不够 */
    @PostMapping("/big")
    public synchronized R<BigIndex.Report> buildBig(@RequestBody BigForm form) throws IOException {
        if (form.count() > MAX_BIG) throw new BizException("最多 " + MAX_BIG + " 件，再多内存放不下");
        big = null;
        Path file = Path.of(props.getDataDir(), "bench.idx");
        big = new BigIndex(form.version(), form.count(), search.dictionary(), search.synonyms(), file);
        return R.ok(big.report);
    }

    @PostMapping("/big/speed")
    public R<List<Double>> bigSpeed(@RequestBody SpeedForm form) {
        BigIndex index = big;
        if (index == null) throw new BizException("先建大索引");
        return R.ok(times(form.queries(), index::search));
    }

    @DeleteMapping("/big")
    public R<Void> dropBig() {
        big = null;
        return R.ok();
    }

    /** 建二十万行的临时表，返回灌数据花了几毫秒 */
    @PostMapping("/table")
    public R<Long> fillTable(@RequestBody BigForm form) {
        if (form.count() > MAX_BIG) throw new BizException("最多 " + MAX_BIG + " 行");
        return R.ok(table.fill(form.count()));
    }

    @PostMapping("/table/speed")
    public R<List<Double>> tableSpeed(@RequestBody SpeedForm form) {
        return R.ok(times(form.queries(), table::search));
    }

    @DeleteMapping("/table")
    public R<Void> dropTable() {
        table.drop();
        return R.ok();
    }

    private static List<Double> times(List<String> queries, Consumer<String> once) {
        // 前几次要现编译代码、现加载数据，偏慢，先空跑一轮不计时
        queries.stream().limit(50).forEach(once);
        List<Double> times = new ArrayList<>();
        for (String q : queries) {
            long start = System.nanoTime();
            once.accept(q);
            times.add(SearchResult.costMs(start));
        }
        return times;
    }
}
