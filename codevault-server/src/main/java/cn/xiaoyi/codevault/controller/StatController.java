package cn.xiaoyi.codevault.controller;

import cn.xiaoyi.codevault.common.BaseResponse;
import cn.xiaoyi.codevault.common.ResultUtils;
import cn.xiaoyi.codevault.model.vo.DayCountVO;
import cn.xiaoyi.codevault.model.vo.StatOverviewVO;
import cn.xiaoyi.codevault.service.StatService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 统计接口
@Validated
@RestController
@RequestMapping("/stat")
@RequiredArgsConstructor
public class StatController {

    private final StatService statService;

    // 看板概览
    @GetMapping("/overview")
    public BaseResponse<StatOverviewVO> overview() {
        return ResultUtils.success(statService.overview());
    }

    // 学习曲线 最近 n 天
    @GetMapping("/trend")
    public BaseResponse<List<DayCountVO>> trend(@RequestParam(defaultValue = "30") @Min(1) @Max(365) Integer days) {
        return ResultUtils.success(statService.trend(days));
    }
}
