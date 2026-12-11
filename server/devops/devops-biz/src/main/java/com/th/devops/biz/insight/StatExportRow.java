package com.th.devops.biz.insight;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.time.LocalDate;

/**
 * 统计导出行
 */
@Data
public class StatExportRow {

    @ExcelProperty("日期")
    private LocalDate statDate;

    @ExcelProperty("应用id")
    private Long appId;

    @ExcelProperty("构建总数")
    private Integer total;

    @ExcelProperty("成功数")
    private Integer success;

    @ExcelProperty("平均时长(秒)")
    private Integer avgDuration;

    @ExcelProperty("P95时长(秒)")
    private Integer p95Duration;

    @ExcelProperty("发布总数")
    private Integer releaseTotal;

    @ExcelProperty("发布失败数")
    private Integer releaseFail;

    @ExcelProperty("回滚次数")
    private Integer rollback;

    @ExcelProperty("发布平均耗时(秒)")
    private Integer avgReleaseDuration;

    @ExcelProperty("成功率")
    private Double successRate;

    @ExcelProperty("发布失败率")
    private Double releaseFailRate;
}
