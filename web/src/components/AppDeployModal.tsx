import { useEffect } from "react";
import { App, Form, Input, InputNumber, Modal, Select, Space, Switch } from "antd";
import { saveAppDeploy } from "@/api/devops";
import { notifyError } from "@/api/request";
import type { AppDeployVO, EnvVO } from "@/types/devops";

interface Props {
  open: boolean;
  env?: EnvVO;
  deploy?: AppDeployVO;
  onCancel: () => void;
  onSaved: () => void;
}

const SCRIPT_MODE_OPTIONS = [
  { value: 1, label: "远程脚本路径" },
  { value: 2, label: "手动脚本" },
  { value: 3, label: "流水线任务脚本" },
];

const PARAMS_HINT: Record<number, string> = {
  1: 'SSH 参数，如 {"targetDir":"/opt/app"}',
  2: 'Docker 参数，如 {"container":"web","ports":"8080:8080"}',
  3: 'K8s 参数，如 {"namespace":"prod","workload":"web","container":"app"}',
};

/**
 * 部署配置表单：一条部署对应一台服务器或一个集群
 */
export default function AppDeployModal({ open, env, deploy, onCancel, onSaved }: Props) {
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const deployType = env?.deployType ?? 1;
  const scriptMode = Form.useWatch("scriptMode", form) ?? 3;

  useEffect(() => {
    if (!open) return;
    form.resetFields();
    form.setFieldsValue(
      deploy
        ? {
            name: deploy.name,
            host: deploy.host,
            port: deploy.port,
            username: deploy.username,
            credential: deploy.credential ?? {},
            deployParamsText: JSON.stringify(deploy.deployParams ?? {}, null, 2),
            scriptMode: deploy.scriptMode ?? 3,
            scriptPath: deploy.scriptPath,
            scriptText: "",
            scriptShell: deploy.scriptShell ?? "bash",
            continueOnError: deploy.continueOnError === 1,
          }
        : {
            port: 22,
            deployParamsText: "{}",
            scriptMode: 3,
            scriptShell: "bash",
            continueOnError: false,
          },
    );
  }, [open, deploy, form]);

  const submit = async () => {
    if (!env) {
      message.error("请先选择环境");
      return;
    }
    const values = await form.validateFields();
    let deployParams: Record<string, unknown> = {};
    try {
      deployParams = values.deployParamsText ? JSON.parse(values.deployParamsText) : {};
    } catch {
      message.error("部署参数不是合法 JSON");
      return;
    }
    try {
      await saveAppDeploy({
        id: deploy?.id,
        envId: env.id,
        name: values.name,
        host: values.host,
        port: values.port,
        username: values.username,
        credential: values.credential ?? {},
        deployParams,
        scriptMode: values.scriptMode,
        scriptPath: values.scriptPath,
        script: values.scriptText,
        scriptShell: values.scriptShell,
        continueOnError: values.continueOnError ? 1 : 0,
      });
      message.success("保存成功");
      onSaved();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <Modal
      title={deploy ? "编辑部署" : "新增部署"}
      open={open}
      onCancel={onCancel}
      onOk={() => void submit()}
      width={720}
    >
      <Form form={form} layout="vertical" requiredMark={false}>
        <Form.Item name="name" label="部署名称" rules={[{ required: true, message: "请输入部署名称" }]} extra="环境内唯一，如 web-01">
          <Input placeholder="web-01" />
        </Form.Item>
        {deployType !== 3 && (
          <Space size="large" style={{ display: "flex" }}>
            <Form.Item
              name="host"
              label="主机地址"
              rules={[{ required: true, message: "请输入主机地址" }]}
              style={{ flex: 2 }}
              extra={deployType === 2 ? "tcp://host:2375 或 unix:///var/run/docker.sock" : "IP 或域名"}
            >
              <Input placeholder="192.168.10.1" />
            </Form.Item>
            {deployType === 1 && (
              <Form.Item name="port" label="SSH 端口" style={{ width: 120 }}>
                <InputNumber min={1} max={65535} placeholder="22" style={{ width: "100%" }} />
              </Form.Item>
            )}
          </Space>
        )}
        {deployType === 1 && (
          <>
            <Form.Item name="username" label="登录用户名" rules={[{ required: true, message: "请输入登录用户名" }]}>
              <Input placeholder="deploy" />
            </Form.Item>
            <Space size="large" style={{ display: "flex" }}>
              <Form.Item name={["credential", "password"]} label="密码" style={{ flex: 1 }} extra="留空表示不修改">
                <Input.Password placeholder="******" />
              </Form.Item>
              <Form.Item name={["credential", "passphrase"]} label="私钥口令" style={{ flex: 1 }}>
                <Input.Password placeholder="可选" />
              </Form.Item>
            </Space>
            <Form.Item name={["credential", "privateKey"]} label="私钥" extra="留空表示不修改；与密码二选一">
              <Input.TextArea rows={4} placeholder="-----BEGIN OPENSSH PRIVATE KEY-----" />
            </Form.Item>
          </>
        )}
        {deployType === 2 && (
          <Form.Item name={["credential", "certPath"]} label="TLS 证书目录" extra="开启 Docker TLS 时填写">
            <Input placeholder="/etc/docker/certs" />
          </Form.Item>
        )}
        {deployType === 3 && (
          <>
            <Form.Item name={["credential", "kubeconfig"]} label="kubeconfig" extra="留空表示不修改；集群内运行可改为 inCluster">
              <Input.TextArea rows={6} placeholder="apiVersion: v1 ..." />
            </Form.Item>
            <Form.Item name={["credential", "inCluster"]} label="使用集群内 ServiceAccount">
              <Select options={[{ value: true, label: "是" }, { value: false, label: "否" }]} />
            </Form.Item>
          </>
        )}
        <Form.Item name="deployParamsText" label="部署参数 JSON" extra={PARAMS_HINT[deployType]}>
          <Input.TextArea rows={4} />
        </Form.Item>
        <Space size="large" style={{ display: "flex" }}>
          <Form.Item name="scriptMode" label="脚本来源" style={{ flex: 1 }}>
            <Select options={SCRIPT_MODE_OPTIONS} />
          </Form.Item>
          <Form.Item name="scriptShell" label="脚本解释器" style={{ width: 140 }}>
            <Select options={[{ value: "bash", label: "bash" }, { value: "sh", label: "sh" }]} />
          </Form.Item>
          <Form.Item name="continueOnError" label="失败后继续" valuePropName="checked" style={{ width: 120 }}>
            <Switch />
          </Form.Item>
        </Space>
        {scriptMode === 1 && (
          <Form.Item name="scriptPath" label="远程脚本路径" rules={[{ required: true, message: "请输入远程脚本路径" }]}>
            <Input placeholder="/opt/thops/deploy.sh" />
          </Form.Item>
        )}
        {scriptMode === 2 && (
          <Form.Item
            name="scriptText"
            label="手动脚本"
            extra={deploy?.scriptConfigured ? "已配置脚本，留空表示不修改" : "脚本将以加密方式存储"}
          >
            <Input.TextArea rows={8} placeholder={"#!/bin/bash\nset -e\n..."} />
          </Form.Item>
        )}
      </Form>
    </Modal>
  );
}
