package cn.xiaoyi.codevault.model.vo;

import lombok.Data;

// 批量导入结果 幂等导入只做增量
@Data
public class ImportResultVO {

    private Integer total;

    private Integer inserted;

    private Integer skipped;

    public ImportResultVO() {
    }

    public ImportResultVO(Integer total, Integer inserted, Integer skipped) {
        this.total = total;
        this.inserted = inserted;
        this.skipped = skipped;
    }
}
