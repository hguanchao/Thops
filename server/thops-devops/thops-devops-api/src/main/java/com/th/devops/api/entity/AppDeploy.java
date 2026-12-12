package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用部署：应用环境下的一台服务器或一个集群
 */
@Data
@TableName("dev_app_deploy")
@EqualsAndHashCode(callSuper = true)
public class AppDeploy extends BaseEntity {

    @TableId
    private Long id;

    /**
     * 应用环境id
     */
    private Long envId;

    /**
     * 部署名称，环境内唯一
     */
    private String name;

    /**
     * 主机地址
     */
    private String host;

    private Integer port;

    private String username;

    /**
     * 凭据的 AES-GCM 密文 JSON
     */
    private String credentialCipher;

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
     * 失败后是否继续 0=否 1=是
     */
    private Integer continueOnError;
}
