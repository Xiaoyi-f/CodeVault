package cn.xiaoyi.codevault.service;

import cn.xiaoyi.codevault.model.dto.SnippetSaveDTO;
import cn.xiaoyi.codevault.model.vo.LineNoteVO;
import java.util.List;

// 行注解业务接口
public interface LineNoteService {

    void replaceLines(Long snippetId, List<SnippetSaveDTO.LineNoteItem> lines);

    List<LineNoteVO> listBySnippet(Long snippetId);
}
