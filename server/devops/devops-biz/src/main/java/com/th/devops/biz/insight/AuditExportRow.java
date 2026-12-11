package com.th.devops.biz.insight;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 审计导出行
 */
@Data
public class AuditExportRow {

    @ExcelProperty("用户账号")
    private String userAccount;

    @ExcelProperty("动作")
    private String action;

    @ExcelProperty("对象")
    private String target;

    @ExcelProperty("对象id")
    private String targetId;

    @ExcelProperty("变更前")
    private String beforeValue;

    @ExcelProperty("变更后")
    private String afterValue;

    @ExcelProperty("IP")
    private String ip;

    @ExcelProperty("时间")
    private Date createTime;
}
