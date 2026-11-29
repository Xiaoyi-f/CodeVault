package cn.xiaoyi.codevault.service.impl;

import cn.xiaoyi.codevault.mapper.LineNoteMapper;
import cn.xiaoyi.codevault.model.dto.SnippetSaveDTO;
import cn.xiaoyi.codevault.model.po.LineNotePO;
import cn.xiaoyi.codevault.model.vo.LineNoteVO;
import cn.xiaoyi.codevault.service.LineNoteService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

// 行注解业务实现 先清后插保证行号唯一
@Slf4j
@Service
@RequiredArgsConstructor
public class LineNoteServiceImpl extends ServiceImpl<LineNoteMapper, LineNotePO> implements LineNoteService {

    private final LineNoteMapper lineNoteMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceLines(Long snippetId, List<SnippetSaveDTO.LineNoteItem> lines) {
        lineNoteMapper.delete(new LambdaQueryWrapper<LineNotePO>().eq(LineNotePO::getSnippetId, snippetId));
        if (lines == null || lines.isEmpty()) {
            return;
        }
        // 同一批里后写的行覆盖先写的行
        Map<Integer, String> merged = new LinkedHashMap<>();
        for (SnippetSaveDTO.LineNoteItem item : lines) {
            if (item == null || item.getLineNo() == null || item.getLineNo() < 1
                    || !StringUtils.hasText(item.getNote())) {
                continue;
            }
            merged.put(item.getLineNo(), item.getNote().trim());
        }
        for (Map.Entry<Integer, String> entry : merged.entrySet()) {
            LineNotePO po = new LineNotePO();
            po.setSnippetId(snippetId);
            po.setLineNo(entry.getKey());
            po.setNote(entry.getValue());
            lineNoteMapper.insert(po);
        }
    }

    @Override
    public List<LineNoteVO> listBySnippet(Long snippetId) {
        List<LineNotePO> list = lineNoteMapper.selectList(new LambdaQueryWrapper<LineNotePO>()
                .eq(LineNotePO::getSnippetId, snippetId)
                .orderByAsc(LineNotePO::getLineNo));
        return list.stream().map(po -> {
            LineNoteVO vo = new LineNoteVO();
            vo.setLineNo(po.getLineNo());
            vo.setNote(po.getNote());
            return vo;
        }).collect(Collectors.toList());
    }
}
