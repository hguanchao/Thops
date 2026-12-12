import { useCallback, useEffect, useMemo, useState } from "react";
import {
  App,
  Alert,
  Button,
  Card,
  Col,
  Descriptions,
  Empty,
  Form,
  Input,
  Modal,
  Popconfirm,
  Row,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
} from "antd";
import { ArrowLeft, GitBranch, Pencil, Play, Plus, Trash2, Webhook, Wifi } from "lucide-react";
import { Link, useParams } from "react-router-dom";
import {
  appBranches,
  appCommits,
  appDetail,
  appMembers,
  appOverview,
  bindRepo,
  deleteAppDeploys,
  deleteAppMembers,
  deleteEnvs,
  generateWebhook,
  pageAppDeploys,
  pageEnvs,
  pagePipelines,
  pageRepos,
  saveAppMember,
  testAppDeploy,
  triggerApp,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import { pageList as systemPageList } from "@/api/system";
import AppDeployModal from "@/components/AppDeployModal";
import EnvModal from "@/components/EnvModal";
import StatusTag from "@/components/StatusTag";
import { APP_STATUS, DEPLOY_TYPE, ENV_TYPE, MEMBER_ROLE, RELEASE_STATUS, RUN_STATUS } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import { useAuthStore } from "@/stores/auth";
import type {
  AppDeployVO,
  AppMemberVO,
  AppOverviewVO,
  AppVO,
  CommitVO,
  EnvVO,
  PipelineVO,
  RepoVO,
  WebhookVO,
} from "@/types/devops";
import { formatDuration } from "@/utils/format";

interface UserSummary {
  id: string;
  account: string;
  nickname?: string;
}

const SCRIPT_MODE: Record<number, string> = {
  1: "远程脚本",
  2: "手动脚本",
  3: "任务脚本",
};

export default function AppDetailPage() {
  const { id = "" } = useParams();
  const { message } = App.useApp();
  const { can } = usePermission();
  const [app, setApp] = useState<AppVO>();
  const [overview, setOverview] = useState<AppOverviewVO>();
  const [members, setMembers] = useState<AppMemberVO[]>([]);
  const [envs, setEnvs] = useState<EnvVO[]>([]);
  const [pipelines, setPipelines] = useState<PipelineVO[]>([]);
  const [repos, setRepos] = useState<RepoVO[]>([]);
  const [users, setUsers] = useState<UserSummary[]>([]);
  const currentUser = useAuthStore((state) => state.user);
  const [branches, setBranches] = useState<string[]>([]);
  const [selectedBranch, setSelectedBranch] = useState<string>();
  const [commits, setCommits] = useState<CommitVO[]>([]);

  const [triggerOpen, setTriggerOpen] = useState(false);
  const [triggerForm] = Form.useForm();
  const [webhook, setWebhook] = useState<WebhookVO>();
  const [memberOpen, setMemberOpen] = useState(false);
  const [memberForm] = Form.useForm();
  const [bindRepoId, setBindRepoId] = useState<string>();

  const [envOpen, setEnvOpen] = useState(false);
  const [editingEnv, setEditingEnv] = useState<EnvVO>();
  const [deployEnv, setDeployEnv] = useState<EnvVO>();
  const [deploys, setDeploys] = useState<AppDeployVO[]>([]);
  const [deployOpen, setDeployOpen] = useState(false);
  const [editingDeploy, setEditingDeploy] = useState<AppDeployVO>();

  const load = useCallback(async () => {
    if (!id) return;
    try {
      const [detail, ov, memberList, envPage, pipelinePage] = await Promise.all([
        appDetail(id),
        appOverview(id),
        appMembers(id),
        pageEnvs({ current: 1, size: 200, appId: id }),
        pagePipelines({ current: 1, size: 100, appId: id }),
      ]);
      setApp(detail);
      setOverview(ov);
      setMembers(memberList);
      setEnvs(envPage.records);
      setPipelines(pipelinePage.records);
      setBindRepoId(detail.repoId);
    } catch (error) {
      notifyError(error);
    }
  }, [id]);

  const loadDeploys = async (envId: string) => {
    try {
      const data = await pageAppDeploys({ current: 1, size: 200, envId });
      setDeploys(data.records);
    } catch (error) {
      notifyError(error);
    }
  };

  useEffect(() => {
    void load();
    void pageRepos({ current: 1, size: 100 }).then((data) => setRepos(data.records)).catch(() => setRepos([]));
    void systemPageList<UserSummary>("user", { current: 1, size: 200 })
      .then((data) => setUsers(data.records))
      .catch(() => setUsers([]));
  }, [load]);

  useEffect(() => {
    if (!id || branches.length === 0) return;
    const branch = selectedBranch ?? app?.defaultBranch ?? branches[0];
    setSelectedBranch(branch);
    void appCommits(id, branch).then(setCommits).catch(() => setCommits([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [branches, selectedBranch, id]);

  const loadBranches = async () => {
    try {
      const list = await appBranches(id);
      setBranches(list);
      message.success(`已加载 ${list.length} 个分支`);
    } catch (error) {
      notifyError(error);
    }
  };

  const userOptions = currentUser && !users.some((item) => item.id === currentUser.userId)
    ? [{ id: currentUser.userId, account: currentUser.account, nickname: currentUser.nickname }, ...users]
    : users;

  const mainPipeline = useMemo(
    () => pipelines.find((item) => item.id === app?.mainPipelineId),
    [pipelines, app],
  );

  const openTrigger = () => {
    if (app?.repoId && branches.length === 0) {
      void loadBranches();
    }
    triggerForm.resetFields();
    triggerForm.setFieldsValue({
      pipelineId: app?.mainPipelineId ?? pipelines[0]?.id,
      branch: app?.defaultBranch,
      envId: envs.find((item) => item.status === 1)?.id,
    });
    setTriggerOpen(true);
  };

  const doTrigger = async () => {
    const values = await triggerForm.validateFields();
    try {
      const { variablesText, ...rest } = values;
      const variables = variablesText ? JSON.parse(variablesText) : undefined;
      const runId = await triggerApp({ appId: id, ...rest, variables });
      message.success("构建已触发");
      setTriggerOpen(false);
      window.location.href = `/runs/${runId}`;
    } catch (error) {
      notifyError(error);
    }
  };

  const createWebhook = async () => {
    try {
      setWebhook(await generateWebhook(id));
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const bind = async () => {
    try {
      await bindRepo(id, bindRepoId);
      message.success("绑定成功");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const addMember = async () => {
    const values = await memberForm.validateFields();
    try {
      await saveAppMember({ appId: id, ...values });
      message.success("保存成功");
      setMemberOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const removeMember = async (memberId: string) => {
    try {
      await deleteAppMembers([memberId]);
      message.success("已移除");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const openDeploys = (env: EnvVO) => {
    setDeployEnv(env);
    setDeploys([]);
    void loadDeploys(env.id);
  };

  const openDeploy = (deploy?: AppDeployVO) => {
    setEditingDeploy(deploy);
    setDeployOpen(true);
  };

  const refreshDeployEnv = async () => {
    if (deployEnv) {
      await loadDeploys(deployEnv.id);
    }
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

  const removeDeploy = async (deployId: string) => {
    try {
      await deleteAppDeploys([deployId]);
      message.success("已删除");
      await refreshDeployEnv();
    } catch (error) {
      notifyError(error);
    }
  };

  const removeEnv = async (envId: string) => {
    try {
      await deleteEnvs([envId]);
      message.success("已删除");
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <Space style={{ marginBottom: 8 }}>
        <Link to="/apps">
          <Button size="small" type="text" icon={<ArrowLeft size={14} />}>
            返回应用列表
          </Button>
        </Link>
      </Space>
      <h2 className="page-title">
        {app ? `${app.name}（${app.code}）` : "应用详情"}{" "}
        {app && <StatusTag map={APP_STATUS} value={app.status} />}
      </h2>
      <p className="page-desc">应用运行态、成员、代码源与环境的统一入口。</p>

      {app && (
        <Card style={{ marginBottom: 16 }}>
          <Descriptions column={4} size="small">
            <Descriptions.Item label="所属项目">{app.projectName ?? "-"}</Descriptions.Item>
            <Descriptions.Item label="代码源">{app.repoName ?? "未绑定"}</Descriptions.Item>
            <Descriptions.Item label="默认分支">{app.defaultBranch ?? "-"}</Descriptions.Item>
            <Descriptions.Item label="主流水线">{mainPipeline?.name ?? "未设置"}</Descriptions.Item>
          </Descriptions>
          <Space style={{ marginTop: 12 }}>
            {can("thops:app:trigger") && (
              <Button type="primary" icon={<Play size={14} />} onClick={openTrigger} disabled={app.status === 2}>
                发起构建
              </Button>
            )}
            {can("thops:appRepo:webhook") && app.repoId && (
              <Button icon={<Webhook size={14} />} onClick={() => void createWebhook()}>
                生成 Webhook 密钥
              </Button>
            )}
            <Link to={`/pipelines?appId=${id}`}>
              <Button>查看流水线</Button>
            </Link>
          </Space>
        </Card>
      )}

      <Tabs
        items={[
          {
            key: "overview",
            label: "运行态概览",
            children: (
              <Row gutter={16}>
                <Col xs={24} xl={15}>
                  <Card title="最近 10 次运行" size="small">
                    <Table
                      size="small"
                      rowKey="id"
                      pagination={false}
                      dataSource={overview?.recentRuns ?? []}
                      locale={{ emptyText: <Empty description="暂无运行" /> }}
                      columns={[
                        {
                          title: "流水线",
                          render: (_, row) => <Link to={`/runs/${row.id}`}>{row.pipelineName ?? row.pipelineCode}</Link>,
                        },
                        { title: "分支", dataIndex: "branch", width: 120 },
                        { title: "状态", width: 100, render: (_, row) => <StatusTag map={RUN_STATUS} value={row.status} /> },
                        { title: "耗时", width: 90, render: (_, row) => formatDuration(row.duration) },
                        { title: "创建时间", dataIndex: "createTime", width: 160 },
                      ]}
                    />
                  </Card>
                </Col>
                <Col xs={24} xl={9}>
                  <Card title="最新制品" size="small" style={{ marginBottom: 12 }}>
                    {overview?.lastArtifact ? (
                      <Descriptions column={1} size="small">
                        <Descriptions.Item label="镜像">{overview.lastArtifact.image}</Descriptions.Item>
                        <Descriptions.Item label="tag">{overview.lastArtifact.tag}</Descriptions.Item>
                        <Descriptions.Item label="digest">{overview.lastArtifact.digest}</Descriptions.Item>
                        <Descriptions.Item label="晋级">{overview.lastArtifact.promoted === 1 ? "是" : "否"}</Descriptions.Item>
                      </Descriptions>
                    ) : (
                      <Empty description="暂无制品" />
                    )}
                  </Card>
                  <Card title="最近发布" size="small" style={{ marginBottom: 12 }}>
                    {overview?.lastRelease ? (
                      <Descriptions column={1} size="small">
                        <Descriptions.Item label="发布单">
                          <Link to={`/releases/${overview.lastRelease.id}`}>{overview.lastRelease.id}</Link>
                        </Descriptions.Item>
                        <Descriptions.Item label="状态">
                          <StatusTag map={RELEASE_STATUS} value={overview.lastRelease.status} />
                        </Descriptions.Item>
                        <Descriptions.Item label="环境">{overview.lastRelease.envName ?? overview.lastRelease.envCode}</Descriptions.Item>
                      </Descriptions>
                    ) : (
                      <Empty description="暂无发布" />
                    )}
                  </Card>
                  <Card title="环境状态" size="small">
                    {(overview?.envStatuses ?? []).length === 0 ? (
                      <Empty description="尚未配置环境" />
                    ) : (
                      <Space direction="vertical" style={{ width: "100%" }}>
                        {overview?.envStatuses.map((item) => (
                          <div key={item.envId} style={{ display: "flex", justifyContent: "space-between" }}>
                            <span>
                              {item.envName}（{item.envCode}）
                            </span>
                            <StatusTag map={RELEASE_STATUS} value={item.status} />
                          </div>
                        ))}
                      </Space>
                    )}
                  </Card>
                </Col>
              </Row>
            ),
          },
          {
            key: "members",
            label: "成员与角色",
            children: (
              <Card
                size="small"
                extra={
                  can("thops:app:member") && (
                    <Button
                      size="small"
                      icon={<Plus size={14} />}
                      onClick={() => {
                        memberForm.resetFields();
                        setMemberOpen(true);
                      }}
                    >
                      添加成员
                    </Button>
                  )
                }
              >
                <Table<AppMemberVO>
                  size="small"
                  rowKey="id"
                  pagination={false}
                  dataSource={members}
                  columns={[
                    {
                      title: "用户",
                      dataIndex: "userId",
                      render: (value: string) => {
                        const user = users.find((item) => item.id === value);
                        return user ? `${user.nickname ?? user.account}（${user.account}）` : value;
                      },
                    },
                    { title: "角色", dataIndex: "role", render: (value: string) => MEMBER_ROLE[value] ?? value },
                    {
                      title: "操作",
                      width: 80,
                      render: (_, row) =>
                        can("thops:app:member") && (
                          <Popconfirm title="移除该成员？" onConfirm={() => void removeMember(row.id)}>
                            <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                          </Popconfirm>
                        ),
                    },
                  ]}
                />
              </Card>
            ),
          },
          {
            key: "repo",
            label: "代码源",
            children: (
              <>
                <Card size="small" style={{ marginBottom: 16 }}>
                  <Space wrap>
                    <Select
                      style={{ width: 260 }}
                      placeholder="选择代码源"
                      value={bindRepoId}
                      onChange={setBindRepoId}
                      options={repos.map((item) => ({ value: item.id, label: item.name }))}
                    />
                    <Button onClick={() => void bind()}>保存绑定</Button>
                    <Button icon={<GitBranch size={14} />} onClick={() => void loadBranches()} disabled={!app?.repoId}>
                      加载分支
                    </Button>
                    <Select
                      style={{ width: 220 }}
                      placeholder="分支"
                      value={selectedBranch}
                      onChange={(value) => {
                        setSelectedBranch(value);
                        void appCommits(id, value).then(setCommits).catch(() => setCommits([]));
                      }}
                      options={branches.map((item) => ({ value: item, label: item }))}
                    />
                  </Space>
                  {!app?.repoId && <Alert style={{ marginTop: 12 }} type="info" message="请先绑定代码源，再拉取分支与生成 webhook" />}
                </Card>
                <Card size="small" title="最近提交">
                  <Table<CommitVO>
                    size="small"
                    rowKey="sha"
                    pagination={false}
                    dataSource={commits}
                    locale={{ emptyText: <Empty description="暂无提交" /> }}
                    columns={[
                      { title: "SHA", dataIndex: "sha", width: 120, render: (value: string) => value?.slice(0, 8) },
                      { title: "作者", dataIndex: "author", width: 140 },
                      { title: "时间", dataIndex: "date", width: 180 },
                      { title: "message", dataIndex: "message", ellipsis: true },
                    ]}
                  />
                </Card>
              </>
            ),
          },
          {
            key: "envs",
            label: "环境",
            children: (
              <Card
                size="small"
                extra={
                  can("thops:env:save") && (
                    <Button
                      size="small"
                      icon={<Plus size={14} />}
                      onClick={() => {
                        setEditingEnv(undefined);
                        setEnvOpen(true);
                      }}
                    >
                      新增环境
                    </Button>
                  )
                }
              >
                <Table<EnvVO>
                  size="small"
                  rowKey="id"
                  pagination={false}
                  dataSource={envs}
                  locale={{ emptyText: <Empty description="尚未配置环境" /> }}
                  columns={[
                    { title: "环境", render: (_, row) => `${row.name}（${row.code}）` },
                    { title: "类型", width: 90, render: (_, row) => <Tag>{ENV_TYPE[row.type]}</Tag> },
                    { title: "部署方式", width: 100, render: (_, row) => <Tag>{DEPLOY_TYPE[row.deployType] ?? "-"}</Tag> },
                    { title: "审批", width: 90, render: (_, row) => (row.requireApproval === 1 ? "强制" : "关闭") },
                    { title: "发布窗口", dataIndex: "releaseWindow", width: 130 },
                    { title: "冒烟", width: 90, render: (_, row) => (row.smokeUrl ? "已配置" : "-") },
                    {
                      title: "操作",
                      width: 220,
                      render: (_, row) => (
                        <Space>
                          <Button size="small" type="link" onClick={() => openDeploys(row)}>
                            部署配置
                          </Button>
                          {can("thops:env:save") && (
                            <Button
                              size="small"
                              type="text"
                              icon={<Pencil size={14} />}
                              onClick={() => {
                                setEditingEnv(row);
                                setEnvOpen(true);
                              }}
                            />
                          )}
                          {can("thops:env:deleted") && (
                            <Popconfirm title="删除该环境？" onConfirm={() => void removeEnv(row.id)}>
                              <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                            </Popconfirm>
                          )}
                        </Space>
                      ),
                    },
                  ]}
                />
              </Card>
            ),
          },
        ]}
      />

      <Modal title="发起构建" open={triggerOpen} onCancel={() => setTriggerOpen(false)} onOk={() => void doTrigger()}>
        <Form form={triggerForm} layout="vertical" requiredMark={false}>
          <Form.Item name="pipelineId" label="流水线" rules={[{ required: true, message: "请选择流水线" }]}>
            <Select options={pipelines.map((item) => ({ value: item.id, label: `${item.name}（v${item.currentVersion}）` }))} />
          </Form.Item>
          <Form.Item name="branch" label="分支">
            <Select
              showSearch
              allowClear
              placeholder={app?.defaultBranch ?? "main"}
              options={branches.map((item) => ({ value: item, label: item }))}
            />
          </Form.Item>
          <Form.Item name="baseSha" label="对比基线SHA（可选）" extra="用于预检 AI 代码 diff 审查">
            <Input placeholder="留空自动使用父提交" />
          </Form.Item>
          <Form.Item name="envId" label="环境（含部署阶段时选择）">
            <Select
              allowClear
              options={envs
                .filter((item) => item.status === 1)
                .map((item) => ({ value: item.id, label: `${item.name}（${ENV_TYPE[item.type]}）` }))}
            />
          </Form.Item>
          <Form.Item name="variablesText" label="运行变量 JSON（可选）" extra='例如 {"REGION":"sh"}'>
            <Input.TextArea rows={3} placeholder='{"REGION":"sh"}' />
          </Form.Item>
        </Form>
      </Modal>

      <Modal title="Webhook 配置" open={Boolean(webhook)} onCancel={() => setWebhook(undefined)} footer={null}>
        {webhook && (
          <Space direction="vertical" style={{ width: "100%" }}>
            <Alert type="warning" message="密钥只在生成时展示一次，请立即配置到代码源。" />
            <Input addonBefore="URL" value={webhook.url} readOnly />
            <Input addonBefore="密钥" value={webhook.secret} readOnly />
            <span style={{ color: "var(--th-text-muted)" }}>{webhook.verifyHint}</span>
          </Space>
        )}
      </Modal>

      <Modal title="添加成员" open={memberOpen} onCancel={() => setMemberOpen(false)} onOk={() => void addMember()}>
        <Form form={memberForm} layout="vertical" requiredMark={false}>
          <Form.Item name="userId" label="用户" rules={[{ required: true, message: "请选择用户" }]}>
            <Select
              showSearch
              optionFilterProp="label"
              options={userOptions.map((item) => ({ value: item.id, label: `${item.nickname ?? item.account}（${item.account}）` }))}
            />
          </Form.Item>
          <Form.Item name="role" label="角色" rules={[{ required: true }]}>
            <Select options={Object.entries(MEMBER_ROLE).map(([value, label]) => ({ value, label }))} />
          </Form.Item>
        </Form>
      </Modal>

      <EnvModal
        open={envOpen}
        appId={id}
        env={editingEnv}
        onCancel={() => setEnvOpen(false)}
        onSaved={() => {
          setEnvOpen(false);
          void load();
        }}
      />

      <Modal
        title={`部署配置 - ${deployEnv?.name ?? ""}（${DEPLOY_TYPE[deployEnv?.deployType ?? 0] ?? "-"}）`}
        open={Boolean(deployEnv)}
        onCancel={() => setDeployEnv(undefined)}
        footer={null}
        width={960}
      >
        <Space style={{ marginBottom: 12 }}>
          {can("thops:appDeploy:save") && (
            <Button type="primary" icon={<Plus size={14} />} onClick={() => openDeploy()}>
              新增部署
            </Button>
          )}
        </Space>
        <Table<AppDeployVO>
          size="small"
          rowKey="id"
          pagination={false}
          dataSource={deploys}
          locale={{ emptyText: <Empty description="尚未配置部署" /> }}
          columns={[
            { title: "名称", dataIndex: "name", width: 140 },
            { title: "主机", dataIndex: "host" },
            { title: "端口", dataIndex: "port", width: 80 },
            { title: "用户名", dataIndex: "username", width: 110 },
            {
              title: "部署参数",
              ellipsis: true,
              render: (_, row) => <code>{JSON.stringify(row.deployParams ?? {})}</code>,
            },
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
                    <Popconfirm title="删除该部署？" onConfirm={() => void removeDeploy(row.id)}>
                      <Button size="small" type="text" danger icon={<Trash2 size={14} />} />
                    </Popconfirm>
                  )}
                </Space>
              ),
            },
          ]}
        />
      </Modal>

      <AppDeployModal
        open={deployOpen}
        env={deployEnv}
        deploy={editingDeploy}
        onCancel={() => setDeployOpen(false)}
        onSaved={() => {
          setDeployOpen(false);
          void refreshDeployEnv();
        }}
      />
    </>
  );
}
