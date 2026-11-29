package cn.xiaoyi.codevault.controller;

import cn.xiaoyi.codevault.common.BaseResponse;
import cn.xiaoyi.codevault.common.ResultUtils;
import cn.xiaoyi.codevault.model.vo.NameValueVO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import cn.xiaoyi.codevault.service.SearchService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 全局速查接口
@Validated
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    // 关键词速查
    @GetMapping("/quick")
    public BaseResponse<List<SnippetVO>> quick(@RequestParam @Size(max = 50, message = "关键词不能超过50字") String keyword,
                                               @RequestParam(defaultValue = "20") @Min(1) @Max(50) Integer limit) {
        return ResultUtils.success(searchService.quickSearch(keyword, limit));
    }

    // 热门搜索词
    @GetMapping("/hot")
    public BaseResponse<List<NameValueVO>> hot(@RequestParam(defaultValue = "10") @Min(1) @Max(20) Integer limit) {
        return ResultUtils.success(searchService.hotKeywords(limit));
    }
}
