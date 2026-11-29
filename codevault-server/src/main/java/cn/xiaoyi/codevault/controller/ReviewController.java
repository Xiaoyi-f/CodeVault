package cn.xiaoyi.codevault.controller;

import cn.xiaoyi.codevault.common.BaseResponse;
import cn.xiaoyi.codevault.common.ResultUtils;
import cn.xiaoyi.codevault.model.dto.ReviewSubmitDTO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import cn.xiaoyi.codevault.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 复习接口
@Validated
@RestController
@RequestMapping("/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    // 今日待复习列表
    @GetMapping("/due")
    public BaseResponse<List<SnippetVO>> due(@RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer limit) {
        return ResultUtils.success(reviewService.listDue(limit));
    }

    // 全部可复习候选 掌握度未满 供自定义勾选
    @GetMapping("/candidates")
    public BaseResponse<List<SnippetVO>> candidates(@RequestParam(defaultValue = "200") @Min(1) @Max(500) Integer limit) {
        return ResultUtils.success(reviewService.listCandidates(limit));
    }

    // 提交复习结果 返回下次间隔天数
    @PostMapping("/submit")
    public BaseResponse<Integer> submit(@Valid @RequestBody ReviewSubmitDTO submitDTO) {
        return ResultUtils.success(reviewService.submit(submitDTO));
    }
}
