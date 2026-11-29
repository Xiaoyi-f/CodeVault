package cn.xiaoyi.codevault.model.vo;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

// 片段详情出参 带完整代码与行注解
@Data
@EqualsAndHashCode(callSuper = true)
public class SnippetDetailVO extends SnippetVO {

    private String content;

    private List<LineNoteVO> lines = new ArrayList<>();
}
