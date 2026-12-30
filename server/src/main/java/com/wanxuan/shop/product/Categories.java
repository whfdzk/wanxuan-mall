package com.wanxuan.shop.product;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 类目一共几十个，很少改，每次都要用，整个放内存里。改了类目调 forget() */
@Component
@RequiredArgsConstructor
public class Categories {
    private final CategoryMapper mapper;
    private volatile Map<Long, Category> cache;

    public record Node(long id, String name, String art, List<Node> children) {
    }

    public Map<Long, Category> all() {
        Map<Long, Category> map = cache;
        if (map == null) {
            map = mapper.selectList(Wrappers.<Category>lambdaQuery().orderByAsc(Category::getSort, Category::getId)).stream()
                    .collect(Collectors.toMap(Category::getId, c -> c, (a, b) -> a, java.util.LinkedHashMap::new));
            // 建表后、导入数据前读到的是空的，不要记住
            if (!map.isEmpty()) cache = map;
        }
        return map;
    }

    public void forget() {
        cache = null;
    }

    public Category get(long id) {
        return all().get(id);
    }

    public String name(long id) {
        Category c = get(id);
        return c == null ? "" : c.getName();
    }

    public String art(long id) {
        Category c = get(id);
        return c == null ? "" : c.getArt();
    }

    /** 选了一级类目，就等于选了它下面所有的二级类目 */
    public Set<Long> withChildren(long id) {
        Set<Long> ids = new HashSet<>(Set.of(id));
        all().values().stream().filter(c -> c.getParentId() == id).forEach(c -> ids.add(c.getId()));
        return ids;
    }

    public List<Node> tree() {
        List<Node> tops = new ArrayList<>();
        for (Category top : all().values()) {
            if (top.getParentId() != 0) continue;
            List<Node> children = all().values().stream().filter(c -> c.getParentId().equals(top.getId()))
                    .map(c -> new Node(c.getId(), c.getName(), c.getArt(), List.of())).toList();
            tops.add(new Node(top.getId(), top.getName(), top.getArt(), children));
        }
        return tops;
    }
}
