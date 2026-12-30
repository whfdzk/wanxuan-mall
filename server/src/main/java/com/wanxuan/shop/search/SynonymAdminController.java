package com.wanxuan.shop.search;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 同义词管理。每次改完都让搜索重读一遍，马上生效 */
@RestController
@RequestMapping("/api/admin/synonyms")
@RequiredArgsConstructor
public class SynonymAdminController {
    private static final int MAX_LENGTH = 200;

    private final SynonymMapper synonyms;
    private final SearchService search;

    public record Group(Long id, List<String> words) {
    }

    public record Form(List<String> words) {
    }

    @GetMapping
    public R<List<Group>> list() {
        return R.ok(synonyms.selectList(Wrappers.<Synonym>lambdaQuery().orderByAsc(Synonym::getId)).stream()
                .map(SynonymAdminController::view).toList());
    }

    @PostMapping
    public R<Group> create(@RequestBody Form form) {
        Synonym s = new Synonym();
        s.setWords(clean(form));
        synonyms.insert(s);
        search.reloadSynonyms();
        return R.ok(view(s));
    }

    @PutMapping("/{id}")
    public R<Group> update(@PathVariable long id, @RequestBody Form form) {
        Synonym s = synonyms.selectById(id);
        if (s == null) throw new BizException("这组同义词已经不在了，刷新一下");
        s.setWords(clean(form));
        synonyms.updateById(s);
        search.reloadSynonyms();
        return R.ok(view(s));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable long id) {
        synonyms.deleteById(id);
        search.reloadSynonyms();
        return R.ok();
    }

    private static Group view(Synonym s) {
        return new Group(s.getId(), Csv.split(s.getWords()));
    }

    /** 去掉空的和重复的。逗号是分隔符，中英文逗号都当成“又一个词” */
    private static String clean(Form form) {
        List<String> words = form.words() == null ? List.of()
                : Csv.split(Csv.join(form.words()).replace('，', ',')).stream().distinct().toList();
        if (words.size() < 2) throw new BizException("一组同义词至少要两个词");
        String text = Csv.join(words);
        if (text.length() > MAX_LENGTH) throw new BizException("这一组太长了，拆成两组吧");
        return text;
    }
}
