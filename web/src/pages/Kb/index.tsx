import { useEffect, useState } from "react";
import { App, Button, Form, Input, Modal, Popconfirm, Select, Space, Table, Tabs, Tag } from "antd";
import { Plus, Search, Send } from "lucide-react";
import {
  askKb,
  deleteKbDocuments,
  pageKbDocuments,
  saveKbDocument,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import { usePermission } from "@/hooks/usePermission";
import type { KbAnswerVO, KbDocumentVO } from "@/types/devops";

export default function KbPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [rows, setRows] = useState<KbDocumentVO[]>([]);
  const [keyword, setKeyword] = useState("");
  const [loading, setLoading] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<KbDocumentVO>();
  const [form] = Form.useForm();
  const [question, setQuestion] = useState("");
  const [category, setCategory] = useState<string>();
  const [answer, setAnswer] = useState<KbAnswerVO>();
  const [asking, setAsking] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const data = await pageKbDocuments({ current: 1, size: 50, keyword });
      setRows(data.records);
    } catch (error) {
      notifyError(error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const openEdit = (row?: KbDocumentVO) => {
    setEditing(row);
    form.resetFields();
    form.setFieldsValue(row ?? { enabled: 1 });
    setEditOpen(true);
  };

  const submitEdit = async () => {
    const values = await form.validateFields();
    try {
      await saveKbDocument({ ...values, id: editing?.id });
      message.success("保存成功");
      setEditOpen(false);
      await load();
    } catch (error) {
      notifyError(error);
    }
  };

  const doAsk = async () => {
    if (!question.trim()) {
      message.warning("请输入问题");
      return;
    }
    setAsking(true);
    try {
      setAnswer(await askKb({ question, category, topK: 5 }));
    } catch (error) {
      notifyError(error);
    } finally {
      setAsking(false);
    }
  };

  const columns = [
    { title: "标题", dataIndex: "title" },
    { title: "分类", dataIndex: "category" },
    { title: "来源", dataIndex: "source" },
    { title: "切块数", dataIndex: "chunkCount" },
    { title: "状态", dataIndex: "enabled", render: (value: number) =>
      value === 1 ? <Tag color="green">启用</Tag> : <Tag>停用</Tag> },
    { title: "创建时间", dataIndex: "createTime" },
    { title: "操作", render: (_: unknown, row: KbDocumentVO) => (
      <Space size="small">
        <Button type="link" size="small" onClick={() => openEdit(row)}>编辑</Button>
        {can("thops:kb:save") && (
          <Popconfirm title="确认删除？" onConfirm={() => void deleteKbDocuments([row.id]).then(load).catch(notifyError)}>
            <Button type="link" size="small" danger>删除</Button>
          </Popconfirm>
        )}
      </Space>
    ) },
  ];

  return (
    <div>
      <Tabs items={[
        {
          key: "ask", label: "知识问答", children: (
            <div>
              <Space style={{ marginBottom: 12 }}>
                <Input placeholder="输入分类过滤（可选）" value={category}
                  onChange={(e) => setCategory(e.target.value)} style={{ width: 180 }} />
              </Space>
              <Input.TextArea rows={3} value={question} onChange={(e) => setQuestion(e.target.value)}
                placeholder="请输入问题，例如：生产发布失败后如何回滚？" />
              <Button type="primary" icon={<Send size={14} />} loading={asking}
                onClick={() => void doAsk()} style={{ marginTop: 8 }}>
                提问
              </Button>
              {answer && (
                <div style={{ marginTop: 16 }}>
                  <Tag color={answer.source === 1 ? "green" : "orange"}>
                    {answer.source === 1 ? "AI 生成" : "检索兜底"}
                  </Tag>
                  <div style={{ whiteSpace: "pre-wrap", marginTop: 8 }}>{answer.answer}</div>
                  {answer.hits?.length > 0 && (
                    <Table rowKey="chunkIndex" size="small" style={{ marginTop: 16 }}
                      dataSource={answer.hits} title={() => "引用片段"}
                      columns={[
                        { title: "文档", dataIndex: "title" },
                        { title: "块", dataIndex: "chunkIndex" },
                        { title: "内容", dataIndex: "content", ellipsis: true },
                      ]} />
                  )}
                </div>
              )}
            </div>
          ),
        },
        {
          key: "docs", label: "文档管理", children: (
            <>
              <div style={{ display: "flex", gap: 8, marginBottom: 16 }}>
                <Input prefix={<Search size={14} />} placeholder="标题关键字" allowClear value={keyword}
                  onChange={(e) => setKeyword(e.target.value)} style={{ width: 220 }} />
                <Button type="primary" onClick={() => void load()}>查询</Button>
                {can("thops:kb:save") && <Button icon={<Plus size={14} />} onClick={() => openEdit()}>新增文档</Button>}
              </div>
              <Table rowKey="id" columns={columns} dataSource={rows} loading={loading} size="middle" />
            </>
          ),
        },
      ]} />

      <Modal title={editing ? "编辑文档" : "新增文档"} open={editOpen} onOk={() => void submitEdit()}
        onCancel={() => setEditOpen(false)} width={720}>
        <Form form={form} layout="vertical">
          <Form.Item name="title" label="标题" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="category" label="分类"><Input placeholder="如：运维手册" /></Form.Item>
          <Form.Item name="source" label="来源"><Input /></Form.Item>
          <Form.Item name="content" label="内容" rules={[{ required: true }]}>
            <Input.TextArea rows={10} />
          </Form.Item>
          <Form.Item name="enabled" label="状态">
            <Select options={[{ value: 1, label: "启用" }, { value: 0, label: "停用" }]} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
