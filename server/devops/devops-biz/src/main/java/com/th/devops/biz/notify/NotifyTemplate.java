package com.th.devops.biz.notify;

import com.th.common.core.utils.StrUtil;
import com.th.devops.api.enums.NotifyEventEnum;

import java.util.Map;

/**
 * 通知卡片渲染
 */
public final class NotifyTemplate {

    private NotifyTemplate() {
    }

    /**
     * 渲染 markdown
     *
     * @param event   事件
     * @param context 上下文
     * @return 标题
     */
    public static String title(NotifyEventEnum event) {
        return "Thops · " + event.getDesc();
    }

    /**
     * 渲染 markdown 正文
     *
     * @param event   事件
     * @param context 上下文
     * @return 正文
     */
    public static String render(NotifyEventEnum event, Map<String, Object> context) {
        StringBuilder builder = new StringBuilder();
        builder.append("### ").append(title(event)).append('\n');
        append(builder, "应用", context.get("appName"));
        append(builder, "流水线", context.get("pipelineName"));
        append(builder, "环境", context.get("envName"));
        append(builder, "状态", context.get("statusText"));
        append(builder, "耗时", context.get("duration"));
        append(builder, "触发人", context.get("triggerAccount"));
        append(builder, "结论", context.get("conclusion"));
        Object url = context.get("url");
        if (url != null && StrUtil.isNotBlank(String.valueOf(url))) {
            builder.append("\n[查看详情](").append(url).append(')');
        }
        return builder.toString();
    }

    private static void append(StringBuilder builder, String label, Object value) {
        if (value == null || StrUtil.isBlank(String.valueOf(value))) {
            return;
        }
        builder.append("> ").append(label).append("：").append(value).append('\n');
    }
}
