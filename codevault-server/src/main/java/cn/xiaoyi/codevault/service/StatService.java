package cn.xiaoyi.codevault.service;

import cn.xiaoyi.codevault.model.vo.DayCountVO;
import cn.xiaoyi.codevault.model.vo.StatOverviewVO;
import java.util.List;

// 统计业务接口
public interface StatService {

    StatOverviewVO overview();

    List<DayCountVO> trend(Integer days);
}
