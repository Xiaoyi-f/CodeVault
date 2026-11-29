package cn.xiaoyi.codevault.mapper;

import cn.xiaoyi.codevault.model.po.LineNotePO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

// 行注解单表操作
@Mapper
public interface LineNoteMapper extends BaseMapper<LineNotePO> {
}
