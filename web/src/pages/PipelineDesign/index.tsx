import { useCallback, useEffect, useMemo, useState } from "react";
import {
  App,
  Button,
  Card,
  Divider,
  Empty,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Switch,
  Tag,
  Tooltip,
} from "antd";
import { ArrowLeft, CheckCircle2, Code2, Plus, Redo2, Save, Settings2, Trash2, Undo2 } from "lucide-react";
import { Link, useParams } from "react-router-dom";
import {
  addEdge,
  Background,
  Controls,
  MiniMap,
  ReactFlow,
  useEdgesState,
  useNodesState,
  type Connection,
  type Edge,
} from "@xyflow/react";
import "@xyflow/react/dist/style.css";
import { listEnvs, pipelineDetail, pipelinePlugins, previewPipeline, savePipeline } from "@/api/devops";
import { notifyError } from "@/api/request";
import { EXECUTOR_TYPE, STAGE_TYPE } from "@/constants/devops";
import { EDGE_STYLE, NODE_STYLE, toDefinition, toEdges, toNodes, type StageNode } from "@/features/pipeline/canvasLayout";
import { defaultExecutor, validateDefinition } from "@/features/pipeline/validation";
import { usePermission } from "@/hooks/usePermission";
import type {
  EnvVO,
  PipelineDefinition,
  PipelineDetailVO,
  PluginVO,
  StageDef,
  TaskDef,
  TriggerRule,
  VariableDef,
} from "@/types/devops";

const DEFAULT_TASKS: Record<number, TaskDef> = {
  1: { key: "t1", plugin: "git-checkout", with: {}, timeout: 300, continueOnFail: false },
  2: { key: "t1", plugin: "maven-build", with: { goal: "clean package -DskipTests" }, timeout: 1200, continueOnFail: false },
  3: { key: "t1", plugin: "maven-build", with: { goal: "test" }, timeout: 1200, continueOnFail: false },
  4: { key: "t1", plugin: "sonar-scan", with: { projectKey: "" }, timeout: 900, continueOnFail: false },
  5: {
    key: "t1",
    plugin: "coverage-check",
    with: { minLine: 80, reportPath: "target/site/jacoco/jacoco.xml" },
    timeout: 300,
    continueOnFail: false,
  },
  6: { key: "t1", plugin: "image-push", with: { image: "" }, timeout: 900, continueOnFail: false },
  7: { key: "t1", plugin: "k8s-deploy", with: { workload: "", container: "app" }, timeout: 600, continueOnFail: false },
  8: { key: "t1", plugin: "http-check", with: { url: "", expectStatus: 200 }, timeout: 300, continueOnFail: false },
};

export default function PipelineDesignPage() {
  const { id = "" } = useParams();
  const { message } = App.useApp();
  const { can } = usePermission();
  const [pipeline, setPipeline] = useState<PipelineDetailVO>();
  const [plugins, setPlugins] = useState<PluginVO[]>([]);
  const [envs, setEnvs] = useState<EnvVO[]>([]);
  const [nodes, setNodes, onNodesChange] = useNodesState<StageNode>([]);
  const [edges, setEdges, onEdgesChange] = useEdgesState<Edge>([]);
  const [history, setHistory] = useState<{ nodes: StageNode[]; edges: Edge[] }[]>([]);
  const [future, setFuture] = useState<{ nodes: StageNode[]; edges: Edge[] }[]>([]);
  const [selectedId, setSelectedId] = useState<string>();
  const [variables, setVariables] = useState<VariableDef[]>([]);
  const [triggers, setTriggers] = useState<TriggerRule[]>([]);
  const [variablesOpen, setVariablesOpen] = useState(false);
  const [triggersOpen, setTriggersOpen] = useState(false);
  const [variablesText, setVariablesText] = useState("[]");
  const [triggersText, setTriggersText] = useState("[]");
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    if (!id) return;
    try {
      const detail = await pipelineDetail(id);
      setPipeline(detail);
      setVariables(detail.definition?.variables ?? []);
      setTriggers(detail.triggers ?? []);
      setVariablesText(JSON.stringify(detail.definition?.variables ?? [], null, 2));
      setTriggersText(JSON.stringify(detail.triggers ?? [], null, 2));
      setNodes(toNodes(detail.definition ?? { version: 1, variables: [], stages: [] }, STAGE_TYPE));
      setEdges(toEdges(detail.definition ?? { version: 1, variables: [], stages: [] }));
      void listEnvs(detail.appId).then(setEnvs).catch(() => setEnvs([]));
    } catch (error) {
      notifyError(error);
    }
  }, [id, setEdges, setNodes]);

  useEffect(() => {
    void load();
    void pipelinePlugins(id).then(setPlugins).catch(() => setPlugins([]));
  }, [load]);

  const selectedNode = nodes.find((node) => node.id === selectedId);
  const selectedStage = selectedNode?.data.stage;

  const pushHistory = useCallback(() => {
    setHistory((current) => [...current.slice(-49), { nodes, edges }]);
    setFuture([]);
  }, [nodes, edges]);

  const undo = () => {
    const previous = history[history.length - 1];
    if (!previous) return;
    setFuture((current) => [{ nodes, edges }, ...current]);
    setHistory((current) => current.slice(0, -1));
    setNodes(previous.nodes);
    setEdges(previous.edges);
    setSelectedId(undefined);
  };

  const redo = () => {
    const next = future[0];
    if (!next) return;
    setHistory((current) => [...current, { nodes, edges }]);
    setFuture((current) => current.slice(1));
    setNodes(next.nodes);
    setEdges(next.edges);
    setSelectedId(undefined);
  };

  const pluginOptions = useMemo(
    () =>
      plugins
        .filter((plugin) => !selectedStage || plugin.stageTypes.includes(selectedStage.type))
        .map((plugin) => ({ value: plugin.code, label: `${plugin.name}（${plugin.code}）` })),
    [plugins, selectedStage],
  );

  const updateStage = (patch: Partial<StageDef>) => {
    if (!selectedId) return;
    pushHistory();
    setNodes((current) =>
      current.map((node) =>
        node.id === selectedId
          ? {
              ...node,
              data: {
                ...node.data,
                stage: { ...node.data.stage, ...patch },
                label: `${STAGE_TYPE[patch.type ?? node.data.stage.type] ?? ""} · ${patch.name ?? node.data.stage.name}`,
              },
            }
          : node,
      ),
    );
  };

  const updateTasks = (tasks: TaskDef[]) => updateStage({ tasks });

  const onConnect = useCallback(
    (connection: Connection) => {
      if (!connection.source || !connection.target || connection.source === connection.target) {
        return;
      }
      const exists = edges.some((edge) => edge.source === connection.source && edge.target === connection.target);
      if (exists) {
        return;
      }
      pushHistory();
      setEdges((current) => addEdge({ ...connection, ...EDGE_STYLE }, current));
    },
    [edges, setEdges, pushHistory],
  );

  const addStage = () => {
    pushHistory();
    const key = `stage-${Date.now().toString(36)}`;
    const stage: StageDef = {
      key,
      name: "新阶段",
      type: 1,
      executor: 1,
      dependsOn: [],
      continueOnFail: false,
      tasks: [{ ...DEFAULT_TASKS[1] }],
      position: { x: 120, y: 80 + nodes.length * 110 },
    };
    setNodes((current) => [
      ...current,
      {
        id: key,
        position: stage.position!,
        data: { label: `${STAGE_TYPE[1]} · ${stage.name}`, stage },
        style: NODE_STYLE,
      },
    ]);
    setSelectedId(key);
  };

  const removeStage = () => {
    if (!selectedId) return;
    pushHistory();
    setNodes((current) => current.filter((node) => node.id !== selectedId));
    setEdges((current) => current.filter((edge) => edge.source !== selectedId && edge.target !== selectedId));
    setSelectedId(undefined);
  };

  const changeType = (type: number) => {
    if (!selectedStage) return;
    const executor = defaultExecutor(type, selectedStage.executor);
    const tasks = [9, 10].includes(type) ? [] : [{ ...(DEFAULT_TASKS[type] ?? DEFAULT_TASKS[1]) }];
    updateStage({ type, executor, tasks, envId: undefined });
  };

  const buildDefinition = (): PipelineDefinition => toDefinition(nodes, edges, variables);

  const save = async (previewOnly = false) => {
    if (!pipeline) return;
    setSaving(true);
    try {
      const definition = buildDefinition();
      const errors = validateDefinition(definition);
      if (errors.length > 0) {
        message.error(errors[0]);
        return;
      }
      const body = {
        id: pipeline.id,
        appId: pipeline.appId,
        code: pipeline.code,
        name: pipeline.name,
        status: pipeline.status,
        description: pipeline.description,
        triggers,
        definition,
      };
      if (previewOnly) {
        await previewPipeline(body);
        message.success("服务端校验通过");
      } else {
        await savePipeline(body);
        message.success("保存成功，已生成新版本");
        await load();
      }
    } catch (error) {
      notifyError(error);
    } finally {
      setSaving(false);
    }
  };

  const applyVariables = () => {
    try {
      const parsed = JSON.parse(variablesText) as VariableDef[];
      setVariables(parsed);
      setVariablesOpen(false);
      message.success("变量已应用，保存后生效");
    } catch {
      message.error("变量不是合法 JSON 数组");
    }
  };

  const applyTriggers = () => {
    try {
      const parsed = JSON.parse(triggersText) as TriggerRule[];
      setTriggers(parsed);
      setTriggersOpen(false);
      message.success("触发规则已应用，保存后生效");
    } catch {
      message.error("触发规则不是合法 JSON 数组");
    }
  };

  return (
    <>
      <Space style={{ marginBottom: 8 }}>
        <Link to="/pipelines">
          <Button size="small" type="text" icon={<ArrowLeft size={14} />}>
            返回流水线
          </Button>
        </Link>
      </Space>
      <h2 className="page-title">
        流水线编排 {pipeline && <Tag color="blue">v{pipeline.currentVersion}</Tag>}
        {pipeline?.locked && <Tag color="gold">当前版本已锁定</Tag>}
      </h2>
      <p className="page-desc">节点即阶段、连线即依赖；保存前服务端校验唯一开始节点、孤立阶段、环与部署环境。</p>

      <Space style={{ marginBottom: 12 }} wrap>
        <Button icon={<Plus size={14} />} onClick={addStage}>
          新增阶段
        </Button>
        <Tooltip title="撤销">
          <Button icon={<Undo2 size={14} />} disabled={history.length === 0} onClick={undo} />
        </Tooltip>
        <Tooltip title="重做">
          <Button icon={<Redo2 size={14} />} disabled={future.length === 0} onClick={redo} />
        </Tooltip>
        <Button icon={<Code2 size={14} />} onClick={() => setVariablesOpen(true)}>
          变量
        </Button>
        <Button icon={<Settings2 size={14} />} onClick={() => setTriggersOpen(true)}>
          触发规则
        </Button>
        <Button icon={<CheckCircle2 size={14} />} loading={saving} onClick={() => void save(true)}>
          校验
        </Button>
        {can("thops:pipeline:save") && (
          <Button type="primary" icon={<Save size={14} />} loading={saving} onClick={() => void save(false)}>
            保存新版本
          </Button>
        )}
        <span style={{ color: "var(--th-text-muted)", fontSize: 12 }}>
          {nodes.length} 个阶段 / {edges.length} 条依赖
        </span>
      </Space>

      <div className="design-layout">
        <div className="canvas-wrap design-canvas">
          <ReactFlow
            nodes={nodes}
            edges={edges}
            onNodesChange={onNodesChange}
            onEdgesChange={onEdgesChange}
            onConnect={onConnect}
            onNodeClick={(_, node) => setSelectedId(node.id)}
            fitView
            proOptions={{ hideAttribution: true }}
          >
            <Background gap={16} />
            <Controls showInteractive={false} />
            <MiniMap pannable zoomable />
          </ReactFlow>
        </div>
        <Card size="small" className="design-inspector" title="阶段属性">
          {!selectedStage ? (
            <Empty description="点击画布节点编辑属性" />
          ) : (
            <Form layout="vertical" size="small">
              <Form.Item label="阶段名称">
                <Input value={selectedStage.name} onChange={(event) => updateStage({ name: event.target.value })} />
              </Form.Item>
              <Form.Item label="阶段标识" extra="保存后作为日志与回调键，不建议修改">
                <Input
                  value={selectedStage.key}
                  onChange={(event) => {
                    const next = event.target.value;
                    if (!/^[a-zA-Z][a-zA-Z0-9_-]{0,63}$/.test(next) && next !== "") return;
                    const oldId = selectedId!;
                    pushHistory();
                    setSelectedId(next);
                    setNodes((current) =>
                      current.map((node) =>
                        node.id === oldId
                          ? {
                              ...node,
                              id: next,
                              data: { ...node.data, stage: { ...node.data.stage, key: next } },
                            }
                          : node,
                      ),
                    );
                    setEdges((current) =>
                      current.map((edge) => ({
                        ...edge,
                        source: edge.source === oldId ? next : edge.source,
                        target: edge.target === oldId ? next : edge.target,
                      })),
                    );
                  }}
                />
              </Form.Item>
              <Form.Item label="阶段类型">
                <Select
                  value={selectedStage.type}
                  onChange={changeType}
                  options={Object.entries(STAGE_TYPE).map(([value, label]) => ({ value: Number(value), label }))}
                />
              </Form.Item>
              <Form.Item label="执行体">
                <Select
                  value={selectedStage.executor}
                  disabled
                  onChange={(value) => updateStage({ executor: value })}
                  options={Object.entries(EXECUTOR_TYPE).map(([value, label]) => ({ value: Number(value), label }))}
                />
              </Form.Item>
              {[7, 10].includes(selectedStage.type) && (
                <Form.Item label="部署环境" required>
                  <Select
                    value={selectedStage.envId}
                    onChange={(value) => updateStage({ envId: value })}
                    options={envs
                      .filter((env) => (selectedStage.type === 7 ? env.type !== 3 : env.type === 3))
                      .map((env) => ({ value: env.id, label: `${env.name}（${env.code}）` }))}
                  />
                </Form.Item>
              )}
              <Form.Item label="失败继续">
                <Switch
                  checked={Boolean(selectedStage.continueOnFail)}
                  onChange={(checked) => updateStage({ continueOnFail: checked })}
                />
              </Form.Item>

              {[9, 10].includes(selectedStage.type) && (
                <p style={{ color: "var(--th-text-muted)", fontSize: 12 }}>
                  {selectedStage.type === 9
                    ? "准入阶段由平台审批状态机执行，无需配置任务"
                    : "生产发布阶段只提交发布单，实际部署、审批与回滚在发布中心完成"}
                </p>
              )}
              {![9, 10].includes(selectedStage.type) && (
                <>
                  <Divider titlePlacement="start" plain>
                    任务
                  </Divider>
                  {selectedStage.tasks.map((task, index) => {
                    const plugin = plugins.find((item) => item.code === task.plugin);
                    return (
                      <Card key={`${selectedStage.key}-${task.key}-${index}`} size="small" style={{ marginBottom: 8 }}>
                        <Space direction="vertical" style={{ width: "100%" }}>
                          <Select
                            size="small"
                            value={task.plugin}
                            options={pluginOptions}
                            style={{ width: "100%" }}
                            onChange={(value) => {
                              const tasks = [...selectedStage.tasks];
                              tasks[index] = { ...tasks[index], plugin: value, with: {} };
                              updateTasks(tasks);
                            }}
                          />
                          <Input
                            size="small"
                            value={task.key}
                            placeholder="任务标识"
                            onChange={(event) => {
                              const tasks = [...selectedStage.tasks];
                              tasks[index] = { ...tasks[index], key: event.target.value };
                              updateTasks(tasks);
                            }}
                          />
                          <Input.TextArea
                            size="small"
                            rows={3}
                            defaultValue={JSON.stringify(task.with ?? {}, null, 2)}
                            placeholder="参数 JSON"
                            onBlur={(event) => {
                              try {
                                const withParams = JSON.parse(event.target.value || "{}") as Record<string, unknown>;
                                const tasks = [...selectedStage.tasks];
                                tasks[index] = { ...tasks[index], with: withParams };
                                updateTasks(tasks);
                              } catch {
                                message.error("任务参数不是合法 JSON");
                              }
                            }}
                          />
                          {plugin?.schema?.required?.length ? (
                            <span style={{ fontSize: 12, color: "var(--th-text-muted)" }}>
                              必填：{plugin.schema.required.join(", ")}
                            </span>
                          ) : null}
                          <Space>
                            <InputNumber
                              size="small"
                              min={1}
                              value={task.timeout}
                              addonAfter="秒"
                              onChange={(value) => {
                                const tasks = [...selectedStage.tasks];
                                tasks[index] = { ...tasks[index], timeout: value ?? 600 };
                                updateTasks(tasks);
                              }}
                            />
                            <Tooltip title="任务失败是否继续">
                              <Switch
                                size="small"
                                checked={Boolean(task.continueOnFail)}
                                onChange={(checked) => {
                                  const tasks = [...selectedStage.tasks];
                                  tasks[index] = { ...tasks[index], continueOnFail: checked };
                                  updateTasks(tasks);
                                }}
                              />
                            </Tooltip>
                            <Button
                              size="small"
                              danger
                              type="text"
                              icon={<Trash2 size={14} />}
                              onClick={() => updateTasks(selectedStage.tasks.filter((_, i) => i !== index))}
                            />
                          </Space>
                        </Space>
                      </Card>
                    );
                  })}
                  <Button
                    size="small"
                    block
                    icon={<Plus size={14} />}
                    onClick={() =>
                      updateTasks([
                        ...selectedStage.tasks,
                        {
                          key: `t${selectedStage.tasks.length + 1}`,
                          plugin: "shell",
                          with: {},
                          timeout: 300,
                          continueOnFail: false,
                        },
                      ])
                    }
                  >
                    添加任务
                  </Button>
                </>
              )}

              <Divider />
              <Button danger block icon={<Trash2 size={14} />} onClick={removeStage}>
                删除阶段
              </Button>
            </Form>
          )}
        </Card>
      </div>

      <Modal title="流水线变量" open={variablesOpen} onCancel={() => setVariablesOpen(false)} onOk={applyVariables} width={620}>
        <p style={{ color: "var(--th-text-muted)" }}>
          格式：[{`{"key":"JAVA_OPTS","value":"-Xmx1g","secret":false}`}]；优先级 运行级 &gt; 环境级 &gt; 流水线级。
        </p>
        <Input.TextArea rows={10} value={variablesText} onChange={(event) => setVariablesText(event.target.value)} />
      </Modal>

      <Modal title="触发规则" open={triggersOpen} onCancel={() => setTriggersOpen(false)} onOk={applyTriggers} width={620}>
        <p style={{ color: "var(--th-text-muted)" }}>
          格式：[{`{"eventType":1,"branchPattern":"feature/*","pathFilter":"src/**"}`}]；eventType 1=Push 2=MR 4=Tag。
        </p>
        <Input.TextArea rows={10} value={triggersText} onChange={(event) => setTriggersText(event.target.value)} />
      </Modal>
    </>
  );
}
