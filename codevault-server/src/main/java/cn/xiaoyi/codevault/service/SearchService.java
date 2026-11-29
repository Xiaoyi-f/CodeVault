package cn.xiaoyi.codevault.service;

import cn.xiaoyi.codevault.model.vo.NameValueVO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import java.util.List;

// 全局速查业务接口
public interface SearchService {

    List<SnippetVO> quickSearch(String keyword, Integer limit);

    List<NameValueVO> hotKeywords(Integer limit);
}
