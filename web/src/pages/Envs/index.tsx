import { useEffect, useState } from "react";
import { App, Button, Card, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Switch, Table, Tabs, Tag } from "antd";
import { Pencil, Plus, Trash2, Wifi } from "lucide-react";
import {
  deleteAppEnvs,
  deleteDeployTargets,
  deleteEnvVariables,
  deleteEnvs,
  pageApps,
  pageAppEnvs,
  pageDeployTargets,
  pageEnvVariables,
  pageEnvs,
  saveAppEnv,
  saveDeployTarget,
  saveEnv,
  saveEnvVariable,
  testDeployTarget,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import { ENV_TYPE, TARGET_TYPE } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { AppEnvVO, AppVO, ApproverConfig, DeployTargetVO, EnvVO, EnvVariableVO, GateThreshold } from "@/types/devops";

export default function EnvsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [envs, setEnvs] = useState<EnvVO[]>([]);
  const [apps, setApps] = useState<AppVO[]>([]);
  const [targets, setTargets] = useState<DeployTargetVO[]>([]);
  const [variables, setVariables] = useState<EnvVariableVO[]>([]);
  const [bindings, setBindings] = useState<AppEnvVO[]>([]);
  const [activeEnv, setActiveEnv] = useState<string>();
  const [tab, setTab] = useState("env");

  const [envForm] = Form.useForm();
  const [targetForm] = Form.useForm();
  const targetType = Form.useWatch("type", targetForm) ?? 1;
  const [variableForm] = Form.useForm();
  const [bindingForm] = Form.useForm();
  const bindingScriptMode = Form.useWatch("scriptMode", bindingForm) ?? 3;
  const [envOpen, setEnvOpen] = useState(false);
  const [targetOpen, setTargetOpen] = useState(false);
  const [variableOpen, setVariableOpen] = useState(false);
  const [bindingOpen, setBindingOpen] = useState(false);
  const [editingEnv, setEditingEnv] = useState<EnvVO>();
  const [editingTarget, setEditingTarget] = useState<DeployTargetVO>();
  const [editingVariable, setEditingVariable] = useState<EnvVariableVO>();
  const [editingBinding, setEditingBinding] = useState<AppEnvVO>();

  const loadEnvs = async () => {
    try {
      const data = await pageEnvs({ current: 1, size: 100 });
      setEnvs(data.records);
      setActiveEnv((current) => current ?? data.records[0]?.id);
    } catch (error) {
      notifyError(error);
    }
  };

  const loadTargets = async (envId?: string) => {
    try {
      const data = await pageDeployTargets({ current: 1, size: 100, envId });
      setTargets(data.records);
    } catch (error) {
      notifyError(error);
    }
  };

  const loadVariables = async (envId?: string) => {
    try {
      const data = await pageEnvVariables({ current: 1, size: 100, envId });
      setVariables(data.records);
    } catch (error) {
      notifyError(error);
    }
  };

  const loadBindings = async () => {
    try {
      const data = await pageAppEnvs({ current: 1, size: 100 });
      setBindings(data.records);
    } catch (error) {
      notifyError(error);
    }
  };

  useEffect(() => {
    void loadEnvs();
    void loadTargets(activeEnv);
    void loadVariables(activeEnv);
    void loadBindings();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activeEnv]);

  useEffect(() => {
    void pageApps({ current: 1, size: 200 }).then((data) => setApps(data.records)).catch(() => setApps([]));
  }, []);

  const openEnv = (env?: EnvVO) => {
    setEditingEnv(env);
    envForm.resetFields();
    envForm.setFieldsValue(
      env
        ? {
            ...env,
            approvers: (env.approvers ?? []).map((item) => ({ ...item, idsText: (item.ids ?? []).join(",") })),
            gates: env.gates ?? [],
          }
        : { type: 1, requireApproval: 0, status: 1, sort: 1, approvers: [], gates: [] },
    );
    setEnvOpen(true);
  };

  const submitEnv = async () => {
    const values = await envForm.validateFields();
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
        id: editingEnv?.id,
        code: values.code,
        name: values.name,
        type: values.type,
        requireApproval: values.requireApproval ? 1 : 0,
        releaseWindow: values.releaseWindow,
        sort: values.sort,
        status: values.status,
        approvers,
        gates,
      });
      message.success("保存成功");
      setEnvOpen(false);
      await loadEnvs();
    } catch (error) {
      notifyError(error);
    }
  };

  const openTarget = (target?: DeployTargetVO) => {
    setEditingTarget(target);
    targetForm.resetFields();
    const config = (target?.config ?? {}) as Record<string, any>;
    targetForm.setFieldsValue(
      target
        ? {
            ...target,
            configText: JSON.stringify(config, null, 2),
            hosts: (Array.isArray(config.hosts) ? config.hosts : config.host ? [config] : []).map(
              (host: Record<string, unknown>) => ({
                ...host,
                password: "",
                privateKey: "",
                passphrase: "",
              }),
            ),
            defaultScriptPath: config.defaultScriptPath,
            continueOnError: config.continueOnError === true,
          }
        : {
            envId: activeEnv,
            type: 1,
            status: 1,
            hosts: [{ port: 22 }],
            defaultScriptPath: "",
            continueOnError: false,
            configText: "{}",
          },
    );
    setTargetOpen(true);
  };

  const submitTarget = async () => {
    const values = await targetForm.validateFields();
    try {
      const advanced = JSON.parse(values.configText || "{}");
      const config =
        values.type === 1 && Array.isArray(values.hosts) && values.hosts.length > 0
          ? {
              ...advanced,
              hosts: values.hosts,
              defaultScriptPath: values.defaultScriptPath || undefined,
              continueOnError: Boolean(values.continueOnError),
            }
          : advanced;
      await saveDeployTarget({
        id: editingTarget?.id,
        envId: values.envId,
        name: values.name,
        type: values.type,
        status: values.status,
        config,
      });
      message.success("保存成功");
      setTargetOpen(false);
      await loadTargets(activeEnv);
    } catch (error) {
      notifyError(error);
    }
  };

  const testTarget = async (id: string) => {
    try {
      const result = await testDeployTarget(id);
      if (result.passed) {
        message.success(`连接成功，耗时 ${result.latencyMs ?? 0}ms`);
      } else {
        message.error(result.message ?? "连接失败");
      }
    } catch (error) {
      notifyError(error);
    }
  };

  const openVariable = (variable?: EnvVariableVO) => {
    setEditingVariable(variable);
    variableForm.resetFields();
    variableForm.setFieldsValue(
      variable
        ? { ...variable, value: undefined }
        : { envId: activeEnv, groupCode: "default", secret: 0 },
    );
    setVariableOpen(true);
  };

  const submitVariable = async () => {
    const values = await variableForm.validateFields();
    try {
      await saveEnvVariable({
        id: editingVariable?.id,
        envId: values.envId,
        groupCode: values.groupCode,
        key: values.key,
        value: values.value,
        secret: values.secret ? 1 : 0,
        remark: values.remark,
      });
      message.success("保存成功");
      setVariableOpen(false);
      await loadVariables(activeEnv);
    } catch (error) {
      notifyError(error);
    }
  };

  const openBinding = (binding?: AppEnvVO) => {
    setEditingBinding(binding);
    bindingForm.resetFields();
    bindingForm.setFieldsValue(
      binding
        ? {
            appId: binding.appId,
            envId: binding.envId,
            targetId: binding.targetId,
            deployParamsText: JSON.stringify(binding.deployParams ?? {}, null, 2),
            scriptMode: binding.scriptMode ?? 3,
            scriptPath: binding.scriptPath,
            scriptShell: binding.scriptShell ?? "bash",
            continueOnError: binding.continueOnError === 1,
            scriptText: "",
          }
        : { appId: apps[0]?.id, envId: activeEnv, deployParamsText: "{}", scriptMode: 3, scriptShell: "bash", continueOnError: false },
    );
    setBindingOpen(true);
  };

  const submitBinding = async () => {
    const values = await bindingForm.validateFields();
    try {
      const deployParams = JSON.parse(values.deployParamsText || "{}");
      await saveAppEnv({
        appId: values.appId,
        envId: values.envId,
        targetId: values.targetId,
        deployParams,
        scriptMode: values.scriptMode,
        scriptPath: values.scriptPath,
        script: values.scriptText,
        scriptShell: values.scriptShell,
        continueOnError: values.continueOnError ? 1 : 0,
      });
      message.success("保存成功");
      setBindingOpen(false);
      await loadBindings();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">环境与配置</h2>
      <p className="page-desc">环境是发布的作用域：部署目标、变量、审批与门禁都在这里收敛。</p>

      <Space style={{ marginBottom: 12 }}>
        <Select
          style={{ width: 260 }}
          value={activeEnv}
          onChange={setActiveEnv}
          placeholder="选择环境（用于目标与变量）"
          options={envs.map((env) => ({ value: env.id, label: `${env.name}（${ENV_TYPE[env.type]}）` }))}
        />
      </Space>

      <Tabs
        activeKey={tab}
        onChange={setTab}
        items={[
          {
            key: "env",
            label: "环境",
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  {can("thops:env:save") && (
                    <Button type="primary" icon={<Plus size={14} />} onClick={() => openEnv()}>
                      新增环境
                    </Button>
                  )}
                </Space>
                <Table<EnvVO>
                  rowKey="id"
                  dataSource={envs}
                  pagination={false}
                  columns={[
                    { title: "环境", render: (_, row) => `${row.name}（${row.code}）` },
                    { title: "类型", width: 90, render: (_, row) => <Tag>{ENV_TYPE[row.type]}</Tag> },
                    { title: "审批", width: 90, render: (_, row) => (row.requireApproval === 1 ? "强制" : "关闭") },
                    { title: "发布窗口", dataIndex: "releaseWindow", width: 140 },
                    { title: "审批人配置", width: 160, render: (_, row) => `${row.approvers?.length ?? 0} 级` },
                    {
                      title: "操作",
                      width: 110,
                      render: (_, row) => (
                        <Space>
                          {can("thops:env:save") && (
                            <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openEnv(row)} />
                          )}
                          {can("thops:env:deleted") && (
                            <Popconfirm
                              title="删除该环境？"
                              onConfirm={() =>
                                void deleteEnvs([row.id]).then(() => loadEnvs()).catch(notifyError)
                              }
                            >
                              <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                            </Popconfirm>
                          )}
                        </Space>
                      ),
                    },
                  ]}
                />
              </>
            ),
          },
          {
            key: "target",
            label: "部署目标",
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  {can("thops:deployTarget:save") && (
                    <Button type="primary" icon={<Plus size={14} />} onClick={() => openTarget()}>
                      新增部署目标
                    </Button>
                  )}
                </Space>
                <Table<DeployTargetVO>
                  rowKey="id"
                  dataSource={targets}
                  pagination={false}
                  columns={[
                    { title: "名称", dataIndex: "name" },
                    { title: "类型", width: 100, render: (_, row) => <Tag>{TARGET_TYPE[row.type]}</Tag> },
                    { title: "环境", width: 140, render: (_, row) => row.envName ?? row.envId },
                    { title: "配置", ellipsis: true, render: (_, row) => <code>{JSON.stringify(row.config)}</code> },
                    {
                      title: "操作",
                      width: 150,
                      render: (_, row) => (
                        <Space>
                          {can("thops:deployTarget:test") && (
                            <Button size="small" type="text" icon={<Wifi size={14} />} onClick={() => void testTarget(row.id)} />
                          )}
                          {can("thops:deployTarget:save") && (
                            <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openTarget(row)} />
                          )}
                          {can("thops:deployTarget:deleted") && (
                            <Popconfirm
                              title="删除该目标？"
                              onConfirm={() =>
                                void deleteDeployTargets([row.id]).then(() => loadTargets(activeEnv)).catch(notifyError)
                              }
                            >
                              <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                            </Popconfirm>
                          )}
                        </Space>
                      ),
                    },
                  ]}
                />
              </>
            ),
          },
          {
            key: "variable",
            label: "环境变量",
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  {can("thops:envVar:save") && (
                    <Button type="primary" icon={<Plus size={14} />} onClick={() => openVariable()}>
                      新增变量
                    </Button>
                  )}
                </Space>
                <Table<EnvVariableVO>
                  rowKey="id"
                  dataSource={variables}
                  pagination={false}
                  columns={[
                    { title: "变量组", dataIndex: "groupCode", width: 130 },
                    { title: "变量名", dataIndex: "key", width: 180 },
                    { title: "值", dataIndex: "value" },
                    { title: "敏感", width: 80, render: (_, row) => (row.secret === 1 ? <Tag color="red">是</Tag> : "否") },
                    { title: "备注", dataIndex: "remark" },
                    {
                      title: "操作",
                      width: 110,
                      render: (_, row) => (
                        <Space>
                          {can("thops:envVar:save") && (
                            <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openVariable(row)} />
                          )}
                          {can("thops:envVar:deleted") && (
                            <Popconfirm
                              title="删除该变量？"
                              onConfirm={() =>
                                void deleteEnvVariables([row.id]).then(() => loadVariables(activeEnv)).catch(notifyError)
                              }
                            >
                              <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                            </Popconfirm>
                          )}
                        </Space>
                      ),
                    },
                  ]}
                />
              </>
            ),
          },
          {
            key: "binding",
            label: "应用环境绑定",
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  {can("thops:appEnv:save") && (
                    <Button type="primary" icon={<Plus size={14} />} onClick={() => openBinding()}>
                      新增绑定
                    </Button>
                  )}
                </Space>
                <Table<AppEnvVO>
                  rowKey="id"
                  dataSource={bindings}
                  pagination={false}
                  columns={[
                    { title: "应用", dataIndex: "appName" },
                    { title: "环境", width: 160, render: (_, row) => `${row.envName}（${ENV_TYPE[row.envType ?? 0] ?? "-"}）` },
                    { title: "部署目标", dataIndex: "targetName", width: 160 },
                    { title: "部署参数", ellipsis: true, render: (_, row) => <code>{JSON.stringify(row.deployParams)}</code> },
                    {
                      title: "操作",
                      width: 110,
                      render: (_, row) => (
                        <Space>
                          {can("thops:appEnv:save") && (
                            <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openBinding(row)} />
                          )}
                          {can("thops:appEnv:deleted") && (
                            <Popconfirm
                              title="删除该绑定？"
                              onConfirm={() => void deleteAppEnvs([row.id]).then(loadBindings).catch(notifyError)}
                            >
                              <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                            </Popconfirm>
                          )}
                        </Space>
                      ),
                    },
                  ]}
                />
              </>
            ),
          },
        ]}
      />

      <Modal title={editingEnv ? "编辑环境" : "新增环境"} open={envOpen} onCancel={() => setEnvOpen(false)} onOk={() => void submitEnv()} width={640}>
        <Form form={envForm} layout="vertical" requiredMark={false}>
          <Form.Item name="code" label="编码" rules={[{ required: true, message: "请输入编码" }]}>
            <Input disabled={Boolean(editingEnv)} placeholder="prod" />
          </Form.Item>
          <Form.Item name="name" label="名称" rules={[{ required: true, message: "请输入名称" }]}>
            <Input />
          </Form.Item>
          <Form.Item name="type" label="类型" rules={[{ required: true }]}>
            <Select options={Object.entries(ENV_TYPE).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          <Form.Item name="requireApproval" label="需要审批" valuePropName="checked">
            <Switch />
          </Form.Item>
          <Form.Item name="releaseWindow" label="发布窗口" extra="HH:mm-HH:mm，留空表示不限制">
            <Input placeholder="09:00-18:00" />
          </Form.Item>
          <Form.Item name="sort" label="排序">
            <Input />
          </Form.Item>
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

      <Modal title={editingTarget ? "编辑部署目标" : "新增部署目标"} open={targetOpen} onCancel={() => setTargetOpen(false)} onOk={() => void submitTarget()} width={640}>
        <Form form={targetForm} layout="vertical" requiredMark={false}>
          <Form.Item name="envId" label="环境" rules={[{ required: true }]}>
            <Select options={envs.map((env) => ({ value: env.id, label: env.name }))} />
          </Form.Item>
          <Form.Item name="name" label="名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="type" label="类型" rules={[{ required: true }]}>
            <Select options={Object.entries(TARGET_TYPE).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          {targetType === 1 ? (
            <>
              <Form.Item name="defaultScriptPath" label="默认远程脚本路径" extra="单机未配置脚本路径时使用">
                <Input placeholder="/opt/thops/deploy.sh" />
              </Form.Item>
              <Form.Item name="continueOnError" label="单机失败后继续" valuePropName="checked">
                <Switch />
              </Form.Item>
              <Form.List name="hosts">
                {(fields, { add, remove }) => (
                  <>
                    {fields.map(({ key, name }) => (
                      <Card key={key} size="small" style={{ marginBottom: 8 }}>
                        <Space direction="vertical" style={{ width: "100%" }}>
                          <Form.Item name={[name, "host"]} label="主机" rules={[{ required: true }]}>
                            <Input placeholder="10.0.0.11" />
                          </Form.Item>
                          <Space wrap>
                            <Form.Item name={[name, "port"]} label="端口">
                              <InputNumber min={1} max={65535} placeholder="22" />
                            </Form.Item>
                            <Form.Item name={[name, "username"]} label="用户名" rules={[{ required: true }]}>
                              <Input placeholder="deploy" />
                            </Form.Item>
                            <Form.Item name={[name, "scriptPath"]} label="脚本路径" style={{ minWidth: 240 }}>
                              <Input placeholder="留空使用默认路径" />
                            </Form.Item>
                          </Space>
                          <Space wrap>
                            <Form.Item name={[name, "password"]} label="密码">
                              <Input.Password placeholder="留空表示不修改" />
                            </Form.Item>
                            <Form.Item name={[name, "privateKey"]} label="私钥">
                              <Input.Password placeholder="留空表示不修改" />
                            </Form.Item>
                            <Form.Item name={[name, "passphrase"]} label="私钥口令">
                              <Input.Password placeholder="可选" />
                            </Form.Item>
                          </Space>
                          <Button danger size="small" onClick={() => remove(name)}>
                            移除主机
                          </Button>
                        </Space>
                      </Card>
                    ))}
                    <Button type="dashed" block onClick={() => add({ port: 22 })}>
                      添加主机
                    </Button>
                  </>
                )}
              </Form.List>
            </>
          ) : (
            <Form.Item name="configText" label="配置 JSON" extra="DOCKER: host；K8S: kubeconfig 或 inCluster">
              <Input.TextArea rows={8} />
            </Form.Item>
          )}
        </Form>
      </Modal>

      <Modal title={editingVariable ? "编辑变量" : "新增变量"} open={variableOpen} onCancel={() => setVariableOpen(false)} onOk={() => void submitVariable()}>
        <Form form={variableForm} layout="vertical" requiredMark={false}>
          <Form.Item name="envId" label="环境" rules={[{ required: true }]}>
            <Select options={envs.map((env) => ({ value: env.id, label: env.name }))} />
          </Form.Item>
          <Form.Item name="groupCode" label="变量组">
            <Input placeholder="default" />
          </Form.Item>
          <Form.Item name="key" label="变量名" rules={[{ required: true }]}>
            <Input placeholder="DATABASE_URL" />
          </Form.Item>
          <Form.Item name="value" label="值" extra={editingVariable ? "留空表示不修改" : undefined}>
            <Input.Password />
          </Form.Item>
          <Form.Item name="secret" label="敏感变量" valuePropName="checked">
            <Switch />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input />
          </Form.Item>
        </Form>
      </Modal>

      <Modal title={editingBinding ? "编辑绑定" : "新增绑定"} open={bindingOpen} onCancel={() => setBindingOpen(false)} onOk={() => void submitBinding()} width={620}>
        <Form form={bindingForm} layout="vertical" requiredMark={false}>
          <Form.Item name="appId" label="应用" rules={[{ required: true }]}>
            <Select
              showSearch
              optionFilterProp="label"
              options={apps.map((app) => ({ value: app.id, label: `${app.name}（${app.code}）` }))}
            />
          </Form.Item>
          <Form.Item name="envId" label="环境" rules={[{ required: true }]}>
            <Select options={envs.map((env) => ({ value: env.id, label: env.name }))} />
          </Form.Item>
          <Form.Item name="targetId" label="部署目标">
            <Select
              allowClear
              options={targets.map((target) => ({ value: target.id, label: `${target.name}（${TARGET_TYPE[target.type]}）` }))}
            />
          </Form.Item>
          <Form.Item name="scriptMode" label="脚本来源">
            <Select
              options={[
                { value: 1, label: "远程脚本路径" },
                { value: 2, label: "手动脚本" },
                { value: 3, label: "流水线任务脚本" },
              ]}
            />
          </Form.Item>
          {bindingScriptMode === 1 && (
            <Form.Item name="scriptPath" label="远程脚本路径" rules={[{ required: true, message: "请输入远程脚本路径" }]}>
              <Input placeholder="/opt/thops/deploy.sh" />
            </Form.Item>
          )}
          {bindingScriptMode === 2 && (
            <Form.Item
              name="scriptText"
              label="手动脚本"
              extra={editingBinding?.scriptConfigured ? "已配置脚本，留空表示不修改" : "脚本将以加密方式存储"}
            >
              <Input.TextArea rows={8} placeholder="#!/bin/bash&#10;set -e&#10;..." />
            </Form.Item>
          )}
          <Form.Item name="scriptShell" label="脚本解释器">
            <Select options={[{ value: "bash", label: "bash" }, { value: "sh", label: "sh" }]} />
          </Form.Item>
          <Form.Item name="continueOnError" label="单机失败后继续" valuePropName="checked">
            <Switch />
          </Form.Item>
          <Form.Item name="deployParamsText" label="部署参数 JSON（高级）">
            <Input.TextArea rows={5} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
