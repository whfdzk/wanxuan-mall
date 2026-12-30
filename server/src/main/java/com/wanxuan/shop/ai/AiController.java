package com.wanxuan.shop.ai;

import com.wanxuan.shop.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    private final ModelClient model;
    private final GuideService guide;
    private final ReviewSummary summary;

    public record Status(String mode, String model) {
    }

    public record TextReq(String text) {
    }

    @GetMapping("/status")
    public R<Status> status() {
        return R.ok(new Status(model.mode(), model.modelName()));
    }

    @PostMapping("/guide")
    public R<GuideService.GuideAnswer> guide(@RequestBody TextReq req) {
        return R.ok(guide.guide(req.text()));
    }

    @GetMapping("/review-summary/{productId}")
    public R<ReviewSummary.Summary> summary(@PathVariable long productId) {
        return R.ok(summary.of(productId));
    }
}
