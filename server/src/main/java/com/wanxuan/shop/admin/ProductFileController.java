package com.wanxuan.shop.admin;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.product.Categories;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传和下载。
 * 上传：商品主图存到磁盘 upload/products 下，文件名用「商品编号-随机串.扩展名」，不信任浏览器给的文件名。
 * 下载：按检索条件导出一份 CSV，浏览器直接落盘，Excel 打开不乱码（带 UTF-8 BOM）。
 */
@RestController
@RequiredArgsConstructor
public class ProductFileController {
    private static final Set<String> IMAGE_EXT = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final long MAX_IMAGE = 5L * 1024 * 1024;
    private static final int MAX_EXPORT = 5000;

    private final ProductQueryMapper queries;
    private final Categories categories;

    @Value("${app.upload-dir:upload}")
    private String uploadDir;

    @PostMapping("/api/admin/files/products/{id}/image")
    public R<Map<String, Object>> uploadImage(@PathVariable long id, @RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw new BizException("没有选到文件");
        if (file.getSize() > MAX_IMAGE) throw new BizException("图片不能超过 5MB");
        String ext = ext(file.getOriginalFilename());
        if (!IMAGE_EXT.contains(ext)) throw new BizException("只收 jpg / png / webp / gif");
        String contentType = file.getContentType();
        boolean octet = contentType == null || contentType.equals("application/octet-stream");
        if (!octet && !contentType.startsWith("image/")) {
            throw new BizException("这个文件看起来不是图片");
        }
        Path dir = Paths.get(uploadDir, "products").toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String name = id + "-" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
        Path target = dir.resolve(name).normalize();
        if (!target.startsWith(dir)) throw new BizException("文件名不合法");
        file.transferTo(target.toFile());
        return R.ok(Map.of("url", "/files/products/" + name, "name", name, "size", file.getSize()));
    }

    @GetMapping("/api/admin/products/export")
    public void export(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String brand,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) Integer minPrice,
                       @RequestParam(required = false) Integer maxPrice,
                       @RequestParam(required = false) String sortBy,
                       HttpServletResponse response) throws IOException {
        ProductQuery q = new ProductQuery(text(keyword), text(brand),
                categoryId == null ? null : List.copyOf(categories.withChildren(categoryId)),
                text(status), minPrice, maxPrice, text(sortBy));
        List<ProductHit> rows = queries.search(q, 0, MAX_EXPORT);

        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Content-Disposition",
                "attachment; filename=\"products.csv\"; filename*=UTF-8''%E5%95%86%E5%93%81%E6%B8%85%E5%8D%95.csv");
        PrintWriter out = response.getWriter();
        out.write('\ufeff');
        out.println("商品编号,标题,品牌,类目,最低价(元),销量,状态,规格数,库存");
        for (ProductHit row : rows) {
            out.println(String.join(",",
                    String.valueOf(row.getId()),
                    cell(row.getTitle()),
                    cell(row.getBrand()),
                    cell(categories.name(row.getCategoryId())),
                    yuan(row.getMinPrice()),
                    String.valueOf(row.getSales()),
                    "ON".equals(row.getStatus()) ? "在售" : "已下架",
                    String.valueOf(row.getSkuCount()),
                    String.valueOf(row.getStock())));
        }
        out.flush();
    }

    /** 分转元，两位小数 */
    private static String yuan(Integer fen) {
        return String.format(Locale.ROOT, "%.2f", (fen == null ? 0 : fen) / 100.0);
    }

    /** 逗号、引号、换行都得包起来，不然 Excel 里会串列 */
    private static String cell(String text) {
        if (text == null) return "";
        String value = text.replace("\"", "\"\"");
        return value.contains(",") || value.contains("\"") || value.contains("\n") ? "\"" + value + "\"" : value;
    }

    private static String ext(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
