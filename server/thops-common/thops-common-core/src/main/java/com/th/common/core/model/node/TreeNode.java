package com.th.common.core.model.node;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 树节点基类，配合 TreeUtil 组树。
 *
 * <p>id 与 parentId 序列化为字符串，前端按 string 处理避免 Long 精度丢失；
 * children 为空时不输出，前端据此判定叶子节点。
 *
 * <p>泛型 T 为子类自身：子类声明为 {@code XxxTree extends TreeNode<XxxTree>} 后，
 * children 的静态类型就是 {@code List<XxxTree>}。否则 Jackson 只能按 TreeNode
 * 序列化子节点，子类的业务字段（名称、路径等）会丢失。
 */
@Data
public class TreeNode<T extends TreeNode<T>> {

    @Schema(description = "节点id")
    @JsonSerialize(using = ToStringSerializer.class)
    protected Long id;

    @Schema(description = "父节点id")
    @JsonSerialize(using = ToStringSerializer.class)
    protected Long parentId;

    @Schema(description = "子节点")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    protected List<T> children = new ArrayList<>();
}
