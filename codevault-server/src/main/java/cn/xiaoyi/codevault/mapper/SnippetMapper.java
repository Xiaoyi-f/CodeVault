package cn.xiaoyi.codevault.mapper;

import cn.xiaoyi.codevault.model.po.SnippetPO;
import cn.xiaoyi.codevault.model.vo.NameValueVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

// 片段单表操作 统计类 SQL 直接注解 不走 XML 全部按用户隔离
@Mapper
public interface SnippetMapper extends BaseMapper<SnippetPO> {

    // 按语言统计片段数 自定义 SQL 不受 @TableLogic 影响需手写 deleted
    @Select("SELECT lang AS name, COUNT(*) AS value FROM cv_snippet "
            + "WHERE deleted = 0 AND user_id = #{userId} GROUP BY lang ORDER BY value DESC")
    List<NameValueVO> countByLang(@Param("userId") Long userId);

    // 按掌握度统计片段数
    @Select("SELECT CAST(mastery AS CHAR) AS name, COUNT(*) AS value FROM cv_snippet "
            + "WHERE deleted = 0 AND user_id = #{userId} GROUP BY mastery ORDER BY mastery")
    List<NameValueVO> countByMastery(@Param("userId") Long userId);

    // 平均掌握度 保留两位 无数据时兜底 0
    @Select("SELECT COALESCE(ROUND(AVG(mastery), 2), 0) FROM cv_snippet "
            + "WHERE deleted = 0 AND user_id = #{userId}")
    Double avgMastery(@Param("userId") Long userId);

    // 待复习数量 新片段与到期待复习都算
    @Select("SELECT COUNT(*) FROM cv_snippet WHERE deleted = 0 AND user_id = #{userId} "
            + "AND mastery < 5 AND (next_review_at IS NULL OR next_review_at <= NOW())")
    Long countDue(@Param("userId") Long userId);
}
