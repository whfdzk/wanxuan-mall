package com.wanxuan.shop.search;

import com.wanxuan.shop.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/search")
@RequiredArgsConstructor
public class IndexAdminController {
    private final SearchService search;

    @GetMapping("/index")
    public R<SearchService.IndexInfo> index() {
        return R.ok(search.indexInfo());
    }

    /** 三万件商品一两秒就好，直接等它做完再返回。重建时搜索照常用旧的那份 */
    @PostMapping("/rebuild")
    public R<SearchService.IndexInfo> rebuild() {
        search.rebuild();
        return R.ok(search.indexInfo());
    }
}
