package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用-环境绑定
 */
@Data
@TableName("dev_app_env")
@EqualsAndHashCode(callSuper = true)
public class AppEnv extends BaseEntity {

    @TableId
    private Long id;

    private Long appId;

    private Long envId;

    private Long targetId;

    /**
     * 部署参数 JSON
     */
    private String deployParams;

    /**
     * 脚本来源，见 ScriptModeEnum
     */
    private Integer scriptMode;

    /**
     * 远程脚本路径
     */
    private String scriptPath;

    /**
     * 手动脚本内容密文
     */
    private String scriptCipher;

    /**
     * 脚本解释器
     */
    private String scriptShell;

    /**
     * 单机失败后是否继续 0=否 1=是
     */
    private Integer continueOnError;
}
