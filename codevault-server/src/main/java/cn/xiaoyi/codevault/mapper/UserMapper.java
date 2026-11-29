package cn.xiaoyi.codevault.mapper;

import cn.xiaoyi.codevault.model.po.UserPO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

// 用户单表操作
@Mapper
public interface UserMapper extends BaseMapper<UserPO> {
}
