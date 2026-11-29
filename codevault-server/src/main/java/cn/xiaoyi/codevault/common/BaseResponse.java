package cn.xiaoyi.codevault.common;

import java.io.Serializable;
import lombok.Getter;

// 统一返回体 字段顺序固定 code data message description
@Getter
public class BaseResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int code;
    private final T data;
    private final String message;
    private final String description;

    public BaseResponse(int code, T data, String message, String description) {
        this.code = code;
        this.data = data;
        this.message = message;
        this.description = description;
    }

    public BaseResponse(ErrorCode errorCode) {
        this(errorCode.getCode(), null, errorCode.getMessage(), errorCode.getDescription());
    }
}
