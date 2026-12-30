package com.wanxuan.shop.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Category;
import com.wanxuan.shop.product.CategoryMapper;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.search.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class CategoryAdminController {
    private final CategoryMapper mapper;
    private final ProductMapper products;
    private final Categories categories;
    private final JdbcTemplate jdbc;
    private final SearchService search;

    public record Node(long id, String name, String art, int sort, long productCount, List<Node> children) {
    }

    public record Req(long parentId, String name, String art, int sort) {
    }

    @GetMapping
    public R<List<Node>> tree() {
        Map<Long, Long> counts = new HashMap<>();
        jdbc.query("SELECT category_id, COUNT(*) FROM product GROUP BY category_id", rs -> { counts.put(rs.getLong(1), rs.getLong(2)); });
        List<Category> all = List.copyOf(categories.all().values());
        return R.ok(all.stream().filter(c -> c.getParentId() == 0).map(top -> {
            List<Node> children = all.stream().filter(c -> c.getParentId().equals(top.getId()))
                    .map(c -> new Node(c.getId(), c.getName(), c.getArt(), c.getSort(), counts.getOrDefault(c.getId(), 0L), List.of())).toList();
            return new Node(top.getId(), top.getName(), top.getArt(), top.getSort(), children.stream().mapToLong(Node::productCount).sum(), children);
        }).toList());
    }

    @PostMapping
    public R<Void> add(@RequestBody Req req) {
        save(new Category(), req);
        return R.ok();
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable long id, @RequestBody Req req) {
        Category c = mapper.selectById(id);
        if (c == null) throw new BizException("没有这个类目");
        if (c.getParentId() != req.parentId() && c.getParentId() == 0) throw new BizException("一级类目不能挪到别人下面");
        save(c, req);
        return R.ok();
    }

    private void save(Category c, Req req) {
        ProductAdminService.need(req.name() != null && !req.name().isBlank() && req.name().length() <= 20, "类目名 1 到 20 个字");
        ProductAdminService.need(req.art() != null && req.art().matches("[a-z]{2,20}"), "请选一个图");
        Category parent = req.parentId() == 0 ? null : categories.get(req.parentId());
        ProductAdminService.need(req.parentId() == 0 || parent != null && parent.getParentId() == 0, "只有两级类目，上级要选一级的");
        boolean renamed = c.getId() != null && !c.getName().equals(req.name().trim());
        c.setParentId(req.parentId());
        c.setName(req.name().trim());
        c.setArt(req.art());
        c.setSort(req.sort());
        try {
            mapper.insertOrUpdate(c);
        } catch (DuplicateKeyException e) {
            throw new BizException("同一级下面已经有这个名字了");
        }
        categories.forget();
        // 类目名也写在搜索索引里，改了名要重建
        if (renamed) search.rebuild();
    }

    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable long id) {
        if (categories.withChildren(id).size() > 1) throw new BizException("下面还有类目，先删下面的");
        if (products.selectCount(Wrappers.<Product>lambdaQuery().eq(Product::getCategoryId, id)) > 0) throw new BizException("还有商品在这个类目里，不能删");
        mapper.deleteById(id);
        categories.forget();
        return R.ok();
    }
}
