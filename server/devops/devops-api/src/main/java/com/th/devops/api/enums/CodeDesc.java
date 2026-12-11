package com.th.devops.api.enums;

/**
 * 状态枚举的通用契约
 */
public interface CodeDesc {

    /**
     * 枚举编码，落库值
     *
     * @return 编码
     */
    Integer getCode();

    /**
     * 中文说明
     *
     * @return 说明
     */
    String getDesc();
}
