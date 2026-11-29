package cn.xiaoyi.codevault.mapper;

import cn.xiaoyi.codevault.model.po.ReviewLogPO;
import cn.xiaoyi.codevault.model.vo.DayCountVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

// 复习日志单表操作 趋势查询写注解 SQL 全部按用户隔离
@Mapper
public interface ReviewLogMapper extends BaseMapper<ReviewLogPO> {

    // 指定起始时间之后的每日复习量
    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS day, COUNT(*) AS count FROM cv_review_log "
            + "WHERE user_id = #{userId} AND created_at >= #{start} GROUP BY day ORDER BY day")
    List<DayCountVO> countByDay(@Param("userId") Long userId, @Param("start") LocalDateTime start);

    // 全部有复习记录的日期 倒序 用于算连续打卡
    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS day, COUNT(*) AS count FROM cv_review_log "
            + "WHERE user_id = #{userId} GROUP BY day ORDER BY day DESC LIMIT 400")
    List<DayCountVO> listActiveDays(@Param("userId") Long userId);

    // 今日复习次数
    @Select("SELECT COUNT(*) FROM cv_review_log WHERE user_id = #{userId} AND created_at >= #{start}")
    Long countSince(@Param("userId") Long userId, @Param("start") LocalDateTime start);
}
