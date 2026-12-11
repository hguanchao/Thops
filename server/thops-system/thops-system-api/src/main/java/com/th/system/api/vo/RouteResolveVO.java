package com.th.system.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 前端路由解析结果
 *
 * <p>用于区分「菜单存在但当前用户无权限」与「路径不存在」，
 * 前端据此展示 403 或 404，不在前端维护页面路径清单。
 */
@Data
public class RouteResolveVO implements Serializable {

    @Schema(description = "菜单是否存在")
    private Boolean exists;

    @Schema(description = "当前用户是否有权限")
    private Boolean authorized;

    @Schema(description = "菜单名称")
    private String name;

    @Schema(description = "规范化后的路由地址")
    private String path;

    @Schema(description = "组件路径")
    private String component;

    @Schema(description = "菜单类型 0=目录 1=菜单")
    private Integer type;
}
