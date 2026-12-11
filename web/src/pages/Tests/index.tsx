import { useEffect, useState } from "react";
import { App, Button, Form, Input, Modal, Popconfirm, Select, Space, Table, Tabs, Tag } from "antd";
import { Plus, Search } from "lucide-react";
import {
  deleteTestCases,
  executeTest,
  pageApps,
  pageTestCases,
  pageTestExecutions,
  saveTestCase,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import { usePermission } from "@/hooks/usePermission";
import type { AppVO, ID, TestCaseVO, TestExecutionVO } from "@/types/devops";

const CASE_TYPE: Record<number, string> = { 1: "功能", 2: "接口", 3: "性能" };
const PRIORITY: Record<number, string> = { 1: "高", 2: "中", 3: "低" };
const RESULT: Record<number, string> = { 1: "通过", 2: "失败", 3: "阻塞" };
const RESULT_COLOR: Record<number, string> = { 1: "green", 2: "red", 3: "orange" };

export default function TestsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [rows, setRows] = useState<TestCaseVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [apps, setApps] = useState<AppVO[]>([]);
  const [appId, setAppId] = useState<ID>();
  const [keyword, setKeyword] = useState("");
  const [loading, setLoading] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<TestCaseVO>();
  const [executeOpen, setExecuteOpen] = useState(false);
  const [executing, setExecuting] = useState<TestCaseVO>();
  const [executions, setExecutions] = useState<TestExecutionVO[]>([]);
  const [form] = Form.useForm();
  const [executeForm] = Form.useForm();

  const loadCases = async () => {
    setLoading(true);
    try {
      const data = await pageTestCases({ current, size: 20, appId, keyword });
      setRows(data.records);
      setTotal(data.total);
    } catch (error) {
      notifyError(error);
    } finally {
      setLoading(false);
    }
  };

  const loadExecutions = async () => {
    try {
      const data = await pageTestExecutions({ current: 1, size: 50 });
      setExecutions(data.records);
    } catch (error) {
      notifyError(error);
    }
  };

  useEffect(() => {
    void loadCases();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [current, appId]);

  useEffect(() => {
    void pageApps({ current: 1, size: 200 }).then((data) => setApps(data.records)).catch(() => setApps([]));
    void loadExecutions();
  }, []);

  const openEdit = (row?: TestCaseVO) => {
    setEditing(row);
    form.resetFields();
    form.setFieldsValue(
      row ?? { appId, type: 1, priority: 2, status: 1 },
    );
    setEditOpen(true);
  };

  const submitEdit = async () => {
    const values = await form.validateFields();
    try {
      await saveTestCase({ ...values, id: editing?.id });
      message.success("保存成功");
      setEditOpen(false);
      await loadCases();
    } catch (error) {
      notifyError(error);
    }
  };

  const openExecute = (row: TestCaseVO) => {
    setExecuting(row);
    executeForm.resetFields();
    executeForm.setFieldsValue({ result: 1, duration: 0 });
    setExecuteOpen(true);
  };

  const submitExecute = async () => {
    const values = await executeForm.validateFields();
    try {
      await executeTest({ ...values, caseId: executing?.id });
      message.success("执行结果已记录");
      setExecuteOpen(false);
      await loadCases();
      await loadExecutions();
    } catch (error) {
      notifyError(error);
    }
  };

  const columns = [
    { title: "编码", dataIndex: "code", width: 140 },
    { title: "名称", dataIndex: "name" },
    { title: "应用", dataIndex: "appId", render: (value: ID) => apps.find((a) => a.id === value)?.name ?? value },
    { title: "类型", dataIndex: "type", render: (value: number) => CASE_TYPE[value] ?? value },
    { title: "优先级", dataIndex: "priority", render: (value: number) => PRIORITY[value] ?? value },
    { title: "最近结果", dataIndex: "lastResult", render: (value?: number) =>
      value ? <Tag color={RESULT_COLOR[value]}>{RESULT[value]}</Tag> : <Tag>未执行</Tag> },
    { title: "操作", render: (_: unknown, row: TestCaseVO) => (
      <Space size="small">
        <Button type="link" size="small" onClick={() => openEdit(row)}>编辑</Button>
        {can("thops:test:execute") && (
          <Button type="link" size="small" onClick={() => openExecute(row)}>执行</Button>
        )}
        {can("thops:test:save") && (
          <Popconfirm title="确认删除？" onConfirm={() => void deleteTestCases([row.id]).then(loadCases).catch(notifyError)}>
            <Button type="link" size="small" danger>删除</Button>
          </Popconfirm>
        )}
      </Space>
    ) },
  ];

  return (
    <div>
      <div style={{ display: "flex", gap: 8, marginBottom: 16, flexWrap: "wrap" }}>
        <Select placeholder="应用" allowClear showSearch optionFilterProp="label" value={appId} onChange={setAppId}
          options={apps.map((app) => ({ value: app.id, label: app.name }))} style={{ width: 180 }} />
        <Input prefix={<Search size={14} />} placeholder="名称或编码" allowClear value={keyword}
          onChange={(event) => setKeyword(event.target.value)} style={{ width: 200 }} />
        <Button type="primary" onClick={() => { setCurrent(1); void loadCases(); }}>查询</Button>
        {can("thops:test:save") && <Button icon={<Plus size={14} />} onClick={() => openEdit()}>新增用例</Button>}
      </div>

      <Tabs items={[
        {
          key: "cases", label: "测试用例", children: (
            <Table rowKey="id" columns={columns} dataSource={rows} loading={loading} size="middle"
              pagination={{ current, total, pageSize: 20, onChange: setCurrent }} />
          ),
        },
        {
          key: "executions", label: "执行记录", children: (
            <Table rowKey="id" size="middle" dataSource={executions}
              columns={[
                { title: "用例", dataIndex: "caseName" },
                { title: "结果", dataIndex: "result", render: (value: number) =>
                  <Tag color={RESULT_COLOR[value]}>{RESULT[value]}</Tag> },
                { title: "实际结果", dataIndex: "actual" },
                { title: "耗时(秒)", dataIndex: "duration" },
                { title: "执行时间", dataIndex: "executedAt" },
              ]} />
          ),
        },
      ]} />

      <Modal title={editing ? "编辑用例" : "新增用例"} open={editOpen} onOk={() => void submitEdit()}
        onCancel={() => setEditOpen(false)} width={640}>
        <Form form={form} layout="vertical">
          <Form.Item name="appId" label="应用" rules={[{ required: true }]}>
            <Select options={apps.map((app) => ({ value: app.id, label: app.name }))} />
          </Form.Item>
          <Form.Item name="code" label="编码" rules={[{ required: true }]}>
            <Input disabled={Boolean(editing)} />
          </Form.Item>
          <Form.Item name="name" label="名称" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="type" label="类型" rules={[{ required: true }]}>
            <Select options={Object.entries(CASE_TYPE).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          <Form.Item name="priority" label="优先级" rules={[{ required: true }]}>
            <Select options={Object.entries(PRIORITY).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          <Form.Item name="preCondition" label="前置条件"><Input.TextArea rows={2} /></Form.Item>
          <Form.Item name="steps" label="测试步骤"><Input.TextArea rows={3} /></Form.Item>
          <Form.Item name="expected" label="预期结果"><Input.TextArea rows={2} /></Form.Item>
          <Form.Item name="status" label="状态">
            <Select options={[{ value: 1, label: "启用" }, { value: 0, label: "停用" }]} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal title={`执行用例：${executing?.name ?? ""}`} open={executeOpen} onOk={() => void submitExecute()}
        onCancel={() => setExecuteOpen(false)}>
        <Form form={executeForm} layout="vertical">
          <Form.Item name="result" label="结果" rules={[{ required: true }]}>
            <Select options={Object.entries(RESULT).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          <Form.Item name="duration" label="耗时(秒)"><Input /></Form.Item>
          <Form.Item name="actual" label="实际结果"><Input.TextArea rows={3} /></Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
