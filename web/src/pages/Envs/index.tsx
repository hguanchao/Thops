import { useCallback, useEffect, useState } from "react";
import { App, Button, Card, Empty, Form, Input, Modal, Popconfirm, Select, Space, Switch, Table, Tabs, Tag } from "antd";
import { Pencil, Plus, Trash2, Wifi } from "lucide-react";
import {
  deleteAppDeploys,
  deleteEnvVariables,
  pageAppDeploys,
  pageApps,
  pageEnvVariables,
  pageEnvs,
  saveEnvVariable,
  testAppDeploy,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import AppDeployModal from "@/components/AppDeployModal";
import { DEPLOY_TYPE, ENV_TYPE } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { AppDeployVO, AppVO, EnvVO, EnvVariableVO } from "@/types/devops";

const SCRIPT_MODE: Record<number, string> = {
  1: "远程脚本",
  2: "手动脚本",
  3: "任务脚本",
};

export default function EnvsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [apps, setApps] = useState<AppVO[]>([]);
  const [appId, setAppId] = useState<string>();
  const [envs, setEnvs] = useState<EnvVO[]>([]);
  const [activeEnv, setActiveEnv] = useState<string>();
  const [variables, setVariables] = useState<EnvVariableVO[]>([]);
  const [deploys, setDeploys] = useState<AppDeployVO[]>([]);
  const [tab, setTab] = useState("variable");

  const [variableForm] = Form.useForm();
  const [variableOpen, setVariableOpen] = useState(false);
  const [editingVariable, setEditingVariable] = useState<EnvVariableVO>();
  const [deployOpen, setDeployOpen] = useState(false);
  const [editingDeploy, setEditingDeploy] = useState<AppDeployVO>();

  const currentEnv = envs.find((item) => item.id === activeEnv);

  useEffect(() => {
    void pageApps({ current: 1, size: 200 })
      .then((data) => {
        setApps(data.records);
        setAppId(data.records[0]?.id);
      })
      .catch(() => setApps([]));
  }, []);

  useEffect(() => {
    if (!appId) {
      setEnvs([]);
      setActiveEnv(undefined);
      return;
    }
    void pageEnvs({ current: 1, size: 200, appId })
      .then((data) => {
        setEnvs(data.records);
        setActiveEnv(data.records[0]?.id);
      })
      .catch((error) => {
        notifyError(error);
        setEnvs([]);
      });
  }, [appId]);

  const loadVariables = useCallback(async (envId: string) => {
    try {
      const data = await pageEnvVariables({ current: 1, size: 200, envId });
      setVariables(data.records);
    } catch (error) {
      notifyError(error);
    }
  }, []);

  const loadDeploys = useCallback(async (envId: string) => {
    try {
      const data = await pageAppDeploys({ current: 1, size: 200, envId });
      setDeploys(data.records);
    } catch (error) {
      notifyError(error);
    }
  }, []);

  useEffect(() => {
    if (!currentEnv) {
      setVariables([]);
      setDeploys([]);
      return;
    }
    void loadVariables(currentEnv.id);
    void loadDeploys(currentEnv.id);
  }, [currentEnv, loadVariables, loadDeploys]);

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
      if (activeEnv) await loadVariables(activeEnv);
    } catch (error) {
      notifyError(error);
    }
  };

  const openDeploy = (deploy?: AppDeployVO) => {
    setEditingDeploy(deploy);
    setDeployOpen(true);
  };

  const testDeploy = async (deployId: string) => {
    try {
      const result = await testAppDeploy(deployId);
      if (result.passed) {
        message.success(`连接成功，耗时 ${result.latencyMs ?? 0}ms`);
      } else {
        message.error(result.message ?? "连接失败");
      }
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">环境与配置</h2>
      <p className="page-desc">环境变量与部署配置按应用环境维护，环境本身在应用详情中管理。</p>

      <Space style={{ marginBottom: 12 }} wrap>
        <Select
          style={{ width: 260 }}
          value={appId}
          onChange={setAppId}
          placeholder="选择应用"
          options={apps.map((app) => ({ value: app.id, label: `${app.name}（${app.code}）` }))}
        />
        <Select
          style={{ width: 260 }}
          value={activeEnv}
          onChange={setActiveEnv}
          placeholder="选择环境"
          options={envs.map((env) => ({ value: env.id, label: `${env.name}（${ENV_TYPE[env.type]}）` }))}
        />
        {currentEnv && (
          <Tag>{DEPLOY_TYPE[currentEnv.deployType] ?? "-"}</Tag>
        )}
      </Space>

      {!currentEnv ? (
        <Card size="small">
          <Empty description="请选择应用和环境，或在应用详情中新增环境" />
        </Card>
      ) : (
        <Tabs
          activeKey={tab}
          onChange={setTab}
          items={[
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
                                  void deleteEnvVariables([row.id])
                                    .then(() => (activeEnv ? loadVariables(activeEnv) : undefined))
                                    .catch(notifyError)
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
              key: "deploy",
              label: "部署配置",
              children: (
                <>
                  <Space style={{ marginBottom: 12 }}>
                    {can("thops:appDeploy:save") && (
                      <Button type="primary" icon={<Plus size={14} />} onClick={() => openDeploy()}>
                        新增部署
                      </Button>
                    )}
                  </Space>
                  <Table<AppDeployVO>
                    rowKey="id"
                    dataSource={deploys}
                    pagination={false}
                    columns={[
                      { title: "名称", dataIndex: "name", width: 140 },
                      { title: "主机", dataIndex: "host" },
                      { title: "端口", dataIndex: "port", width: 80 },
                      { title: "用户名", dataIndex: "username", width: 110 },
                      { title: "部署参数", ellipsis: true, render: (_, row) => <code>{JSON.stringify(row.deployParams ?? {})}</code> },
                      { title: "脚本来源", width: 100, render: (_, row) => SCRIPT_MODE[row.scriptMode ?? 3] },
                      {
                        title: "操作",
                        width: 150,
                        render: (_, row) => (
                          <Space>
                            {can("thops:appDeploy:test") && (
                              <Button size="small" type="text" icon={<Wifi size={14} />} onClick={() => void testDeploy(row.id)} />
                            )}
                            {can("thops:appDeploy:save") && (
                              <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openDeploy(row)} />
                            )}
                            {can("thops:appDeploy:deleted") && (
                              <Popconfirm
                                title="删除该部署？"
                                onConfirm={() =>
                                  void deleteAppDeploys([row.id])
                                    .then(() => (activeEnv ? loadDeploys(activeEnv) : undefined))
                                    .catch(notifyError)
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
          ]}
        />
      )}

      <Modal
        title={editingVariable ? "编辑变量" : "新增变量"}
        open={variableOpen}
        onCancel={() => setVariableOpen(false)}
        onOk={() => void submitVariable()}
      >
        <Form form={variableForm} layout="vertical" requiredMark={false}>
          <Form.Item name="envId" label="环境" rules={[{ required: true }]}>
            <Select options={envs.map((env) => ({ value: env.id, label: `${env.name}（${ENV_TYPE[env.type]}）` }))} />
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

      <AppDeployModal
        open={deployOpen}
        env={currentEnv}
        deploy={editingDeploy}
        onCancel={() => setDeployOpen(false)}
        onSaved={() => {
          setDeployOpen(false);
          if (activeEnv) void loadDeploys(activeEnv);
        }}
      />
    </>
  );
}
