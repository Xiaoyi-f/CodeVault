package cn.xiaoyi.codevault.service;

import cn.xiaoyi.codevault.model.dto.SnippetQueryDTO;
import cn.xiaoyi.codevault.model.dto.SnippetSaveDTO;
import cn.xiaoyi.codevault.model.vo.ImportResultVO;
import cn.xiaoyi.codevault.model.vo.NameValueVO;
import cn.xiaoyi.codevault.model.vo.SnippetDetailVO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;

// 片段业务接口
public interface SnippetService {

    IPage<SnippetVO> pageSnippet(SnippetQueryDTO queryDTO);

    SnippetDetailVO getDetail(Long id);

    Long saveSnippet(SnippetSaveDTO saveDTO);

    void updateSnippet(SnippetSaveDTO saveDTO);

    void removeSnippet(Long id);

    Integer toggleFavorite(Long id);

    void updateMastery(Long id, Integer mastery);

    ImportResultVO importSnippets(List<SnippetSaveDTO> list);

    List<NameValueVO> listCategories();

    List<NameValueVO> listTagCloud();
}
