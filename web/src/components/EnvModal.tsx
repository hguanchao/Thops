import { useEffect } from "react";
import { App, Button, Form, Input, InputNumber, Modal, Select, Space, Switch } from "antd";
import { Plus, Trash2 } from "lucide-react";
import { saveEnv } from "@/api/devops";
import { notifyError } from "@/api/request";
import { DEPLOY_TYPE, ENV_TYPE } from "@/constants/devops";
import type { ApproverConfig, EnvVO, GateThreshold } from "@/types/devops";

interface Props {
  open: boolean;
  appId?: string;
  env?: EnvVO;
  onCancel: () => void;
  onSaved: () => void;
}

/**
 * 应用环境表单：一个应用的一个环境
 */
export default function EnvModal({ open, appId, env, onCancel, onSaved }: Props) {
  const { message } = App.useApp();
  const [form] = Form.useForm();

  useEffect(() => {
    if (!open) return;
    form.resetFields();
    form.setFieldsValue(
      env
        ? {
            code: env.code,
            name: env.name,
            type: env.type,
            deployType: env.deployType,
            requireApproval: env.requireApproval === 1,
            releaseWindow: env.releaseWindow,
            smokeUrl: env.smokeUrl,
            smokeExpectStatus: env.smokeExpectStatus,
            sort: env.sort,
            approvers: (env.approvers ?? []).map((item) => ({ ...item, idsText: (item.ids ?? []).join(",") })),
            gates: env.gates ?? [],
          }
        : {
            type: 1,
            deployType: 1,
            requireApproval: false,
            sort: 1,
            approvers: [],
            gates: [],
          },
    );
  }, [open, env, form]);

  const submit = async () => {
    if (!appId) {
      message.error("应用不能为空");
      return;
    }
    const values = await form.validateFields();
    try {
      const approvers = (values.approvers ?? []).map((item: ApproverConfig & { idsText?: string }) => ({
        type: item.type,
        ids: String(item.idsText ?? "")
          .split(/[,，|]/)
          .map((value) => value.trim())
          .filter(Boolean)
          .map(Number)
          .filter((id) => Number.isFinite(id)),
      }));
      const gates = (values.gates ?? []).map((item: GateThreshold) => ({
        metric: Number(item.metric),
        operator: item.operator,
        threshold: Number(item.threshold),
        promql: item.promql,
        windowMinutes: item.windowMinutes,
      }));
      await saveEnv({
        id: env?.id,
        appId,
        code: values.code,
        name: values.name,
        type: values.type,
        deployType: values.deployType,
        requireApproval: values.requireApproval ? 1 : 0,
        releaseWindow: values.releaseWindow,
        smokeUrl: values.smokeUrl,
        smokeExpectStatus: values.smokeExpectStatus,
        sort: values.sort,
        status: env?.status ?? 1,
        approvers,
        gates,
      });
      message.success("保存成功");
      onSaved();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <Modal
      title={env ? "编辑环境" : "新增环境"}
      open={open}
      onCancel={onCancel}
      onOk={() => void submit()}
      width={720}
    >
      <Form form={form} layout="vertical" requiredMark={false}>
        <Space size="large" style={{ display: "flex" }}>
          <Form.Item name="code" label="编码" rules={[{ required: true, message: "请输入编码" }]} style={{ flex: 1 }}>
            <Input disabled={Boolean(env)} placeholder="dev" />
          </Form.Item>
          <Form.Item name="name" label="名称" rules={[{ required: true, message: "请输入名称" }]} style={{ flex: 1 }}>
            <Input placeholder="开发环境" />
          </Form.Item>
        </Space>
        <Space size="large" style={{ display: "flex" }}>
          <Form.Item name="type" label="环境类型" rules={[{ required: true }]} style={{ flex: 1 }}>
            <Select options={Object.entries(ENV_TYPE).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          <Form.Item name="deployType" label="部署方式" rules={[{ required: true }]} style={{ flex: 1 }}>
            <Select options={Object.entries(DEPLOY_TYPE).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
        </Space>
        <Space size="large" style={{ display: "flex" }}>
          <Form.Item name="requireApproval" label="需要审批" valuePropName="checked" style={{ flex: 1 }}>
            <Switch />
          </Form.Item>
          <Form.Item name="releaseWindow" label="发布窗口" extra="HH:mm-HH:mm，留空不限制" style={{ flex: 1 }}>
            <Input placeholder="09:00-18:00" />
          </Form.Item>
        </Space>
        <Space size="large" style={{ display: "flex" }}>
          <Form.Item name="smokeUrl" label="冒烟测试地址" extra="发布部署成功后探测，留空跳过" style={{ flex: 2 }}>
            <Input placeholder="http://192.168.10.1:8080/health" />
          </Form.Item>
          <Form.Item name="smokeExpectStatus" label="期望状态码" style={{ flex: 1 }}>
            <InputNumber min={100} max={599} placeholder="200" style={{ width: "100%" }} />
          </Form.Item>
          <Form.Item name="sort" label="排序" style={{ width: 100 }}>
            <InputNumber min={1} style={{ width: "100%" }} />
          </Form.Item>
        </Space>
        <Form.Item label="审批人（按顺序逐级审批）">
          <Form.List name="approvers">
            {(fields, { add, remove }) => (
              <>
                {fields.map(({ key, name, ...restField }) => (
                  <Space key={key} align="baseline" style={{ display: "flex" }}>
                    <Form.Item {...restField} name={[name, "type"]} rules={[{ required: true, message: "请选择类型" }]} style={{ marginBottom: 6 }}>
                      <Select style={{ width: 96 }} options={[{ value: "USER", label: "用户" }, { value: "ROLE", label: "角色" }]} />
                    </Form.Item>
                    <Form.Item {...restField} name={[name, "idsText"]} label="ID（逗号分隔）" rules={[{ required: true, message: "请输入审批人 ID" }]} style={{ marginBottom: 6 }}>
                      <Input placeholder="1,2,3" style={{ width: 200 }} />
                    </Form.Item>
                    <Button type="text" danger icon={<Trash2 size={14} />} onClick={() => remove(name)} />
                  </Space>
                ))}
                <Button type="dashed" block icon={<Plus size={14} />} onClick={() => add({ type: "USER", idsText: "" })}>
                  添加审批级
                </Button>
              </>
            )}
          </Form.List>
        </Form.Item>
        <Form.Item label="发布门禁">
          <Form.List name="gates">
            {(fields, { add, remove }) => (
              <>
                {fields.map(({ key, name, ...restField }) => (
                  <Space key={key} align="baseline" wrap style={{ display: "flex" }}>
                    <Form.Item {...restField} name={[name, "metric"]} label="指标" rules={[{ required: true }]} style={{ marginBottom: 6 }}>
                      <InputNumber placeholder="1-10" style={{ width: 96 }} />
                    </Form.Item>
                    <Form.Item {...restField} name={[name, "operator"]} label="比较" rules={[{ required: true }]} style={{ marginBottom: 6 }}>
                      <Select style={{ width: 80 }} options={[">=", "<=", "=="].map((value) => ({ value, label: value }))} />
                    </Form.Item>
                    <Form.Item {...restField} name={[name, "threshold"]} label="阈值" rules={[{ required: true }]} style={{ marginBottom: 6 }}>
                      <InputNumber style={{ width: 100 }} />
                    </Form.Item>
                    <Form.Item {...restField} name={[name, "promql"]} label="PromQL" style={{ marginBottom: 6 }}>
                      <Input placeholder="可空" style={{ width: 180 }} />
                    </Form.Item>
                    <Form.Item {...restField} name={[name, "windowMinutes"]} label="窗口分钟" style={{ marginBottom: 6 }}>
                      <InputNumber min={0} style={{ width: 100 }} />
                    </Form.Item>
                    <Button type="text" danger icon={<Trash2 size={14} />} onClick={() => remove(name)} />
                  </Space>
                ))}
                <Button type="dashed" block icon={<Plus size={14} />} onClick={() => add({ metric: 1, operator: ">=", threshold: 0 })}>
                  添加门禁
                </Button>
              </>
            )}
          </Form.List>
        </Form.Item>
      </Form>
    </Modal>
  );
}
