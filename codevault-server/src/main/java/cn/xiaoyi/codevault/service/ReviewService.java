package cn.xiaoyi.codevault.service;

import cn.xiaoyi.codevault.model.dto.ReviewSubmitDTO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import java.util.List;

// 复习业务接口
public interface ReviewService {

    List<SnippetVO> listDue(Integer limit);

    List<SnippetVO> listCandidates(Integer limit);

    Integer submit(ReviewSubmitDTO submitDTO);
}
