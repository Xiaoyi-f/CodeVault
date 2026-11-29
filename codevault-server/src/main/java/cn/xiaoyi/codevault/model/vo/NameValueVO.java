package cn.xiaoyi.codevault.model.vo;

import lombok.Data;

// 图表通用出参 name 是维度 value 是数量
@Data
public class NameValueVO {

    private String name;

    private Integer value;

    public NameValueVO() {
    }

    public NameValueVO(String name, Integer value) {
        this.name = name;
        this.value = value;
    }
}
