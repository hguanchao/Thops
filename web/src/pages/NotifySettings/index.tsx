import { useEffect, useState } from "react";
import { App, Button, Form, Input, Modal, Popconfirm, Select, Space, Table, Tabs, Tag } from "antd";
import { Pencil, Plus, RotateCw, Trash2 } from "lucide-react";
import {
  deleteNotifyChannels,
  listEnvs,
  pageApps,
  listNotifyChannels,
  pageNotifyRecords,
  resendNotify,
  saveNotifyChannel,
} from "@/api/devops";
import { notifyError } from "@/api/request";
import StatusTag from "@/components/StatusTag";
import { ENV_TYPE, NOTIFY_EVENT, NOTIFY_STATUS, NOTIFY_TYPE } from "@/constants/devops";
import { usePermission } from "@/hooks/usePermission";
import type { AppVO, EnvVO, NotifyChannelVO, NotifyRecordVO } from "@/types/devops";

export default function NotifySettingsPage() {
  const { message } = App.useApp();
  const { can } = usePermission();
  const [channels, setChannels] = useState<NotifyChannelVO[]>([]);
  const [envs, setEnvs] = useState<EnvVO[]>([]);
  const [apps, setApps] = useState<AppVO[]>([]);
  const [form] = Form.useForm();
  const sendMode = Form.useWatch("sendMode", form) ?? 1;
  const targetMode = Form.useWatch("targetMode", form) ?? 1;
  const channelType = Form.useWatch("type", form) ?? 1;
  const [records, setRecords] = useState<NotifyRecordVO[]>([]);
  const [total, setTotal] = useState(0);
  const [current, setCurrent] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [event, setEvent] = useState<number>();
  const [status, setStatus] = useState<number>();
  const [channelId, setChannelId] = useState<string>();
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<NotifyChannelVO>();

  const loadChannels = async () => {
    try {
      setChannels(await listNotifyChannels());
    } catch (error) {
      notifyError(error);
    }
  };

  const loadRecords = async (page = current, pageSize = size) => {
    setLoading(true);
    try {
      const data = await pageNotifyRecords({ current: page, size: pageSize, event, status, channelId });
      setRecords(data.records);
      setTotal(data.total);
    } catch (error) {
      notifyError(error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadChannels();
    void listEnvs().then(setEnvs).catch(() => setEnvs([]));
    void pageApps({ current: 1, size: 200 }).then((data) => setApps(data.records)).catch(() => setApps([]));
  }, []);

  useEffect(() => {
    void loadRecords(1);
    setCurrent(1);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [event, status, channelId]);

  const openChannel = (channel?: NotifyChannelVO) => {
    setEditing(channel);
    form.resetFields();
    form.setFieldsValue(
      channel
        ? {
            ...channel,
            sendMode: channel.sendMode ?? 1,
            targetMode: channel.targetMode ?? 1,
            memberRoles: channel.memberRoles ?? [],
            webhook: undefined,
            secret: undefined,
            config: undefined,
            enabled: channel.enabled === 1,
          }
        : { type: 1, sendMode: 1, targetMode: 1, memberRoles: [], enabled: true, events: [] },
    );
    setOpen(true);
  };

  const submitChannel = async () => {
    const values = await form.validateFields();
    try {
      await saveNotifyChannel({
        id: editing?.id,
        name: values.name,
        type: values.type,
        sendMode: values.sendMode,
        webhook: values.sendMode === 1 ? values.webhook : undefined,
        secret: values.sendMode === 1 ? values.secret : undefined,
        config: values.sendMode === 2 ? values.config : undefined,
        targetUser: values.sendMode === 2 && values.targetMode === 1 ? values.targetUser : undefined,
        targetMode: values.sendMode === 2 ? values.targetMode : undefined,
        appId: values.sendMode === 2 && values.targetMode === 2 ? values.appId : undefined,
        memberRoles: values.sendMode === 2 && values.targetMode === 2 ? values.memberRoles : undefined,
        envId: values.envId,
        events: values.events,
        enabled: values.enabled ? 1 : 0,
        remark: values.remark,
      });
      message.success("保存成功");
      setOpen(false);
      await loadChannels();
    } catch (error) {
      notifyError(error);
    }
  };

  const resend = async (id: string) => {
    try {
      await resendNotify(id);
      message.success("已重发");
      await loadRecords();
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">通知与集成</h2>
      <p className="page-desc">企业微信与钉钉双通道；通知失败只记录，不影响运行与发布状态。</p>

      <Tabs
        items={[
          {
            key: "channel",
            label: "通知渠道",
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  {can("thops:notify:channel") && (
                    <Button type="primary" icon={<Plus size={14} />} onClick={() => openChannel()}>
                      新增渠道
                    </Button>
                  )}
                </Space>
                <Table<NotifyChannelVO>
                  rowKey="id"
                  dataSource={channels}
                  pagination={false}
                  columns={[
                    { title: "名称", dataIndex: "name" },
                    { title: "类型", width: 90, render: (_, row) => <Tag>{NOTIFY_TYPE[row.type]}</Tag> },
                    { title: "发送方式", width: 110, render: (_, row) => (row.sendMode === 2 ? "应用消息" : "群机器人") },
                    {
                      title: "目标/Webhook",
                      width: 180,
                      ellipsis: true,
                      render: (_, row) => (row.sendMode === 2 ? row.targetUser ?? "-" : row.webhookMask ?? "-"),
                    },
                    { title: "环境", width: 110, render: (_, row) => row.envName ?? "全局" },
                    { title: "凭据", width: 90, render: (_, row) => (row.secretConfigured || row.configConfigured ? "已配置" : "-") },
                    {
                      title: "订阅事件",
                      render: (_, row) =>
                        row.events.length === 0 ? (
                          <Tag>全部</Tag>
                        ) : (
                          row.events.map((item) => <Tag key={item}>{NOTIFY_EVENT[item] ?? item}</Tag>)
                        ),
                    },
                    { title: "启用", width: 80, render: (_, row) => (row.enabled === 1 ? <Tag color="success">是</Tag> : <Tag>否</Tag>) },
                    {
                      title: "操作",
                      width: 110,
                      render: (_, row) => (
                        <Space>
                          {can("thops:notify:channel") && (
                            <Button size="small" type="text" icon={<Pencil size={14} />} onClick={() => openChannel(row)} />
                          )}
                          {can("thops:notify:channel") && (
                            <Popconfirm
                              title="删除该渠道？"
                              onConfirm={() => void deleteNotifyChannels([row.id]).then(loadChannels).catch(notifyError)}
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
            key: "record",
            label: "通知记录",
            children: (
              <>
                <Space style={{ marginBottom: 12 }} wrap>
                  <Select
                    style={{ width: 170 }}
                    allowClear
                    placeholder="事件"
                    value={event}
                    onChange={setEvent}
                    options={Object.entries(NOTIFY_EVENT).map(([value, label]) => ({ value: Number(value), label }))}
                  />
                  <Select
                    style={{ width: 140 }}
                    allowClear
                    placeholder="状态"
                    value={status}
                    onChange={setStatus}
                    options={Object.entries(NOTIFY_STATUS).map(([value, meta]) => ({ value: Number(value), label: meta.text }))}
                  />
                  <Select
                    style={{ width: 180 }}
                    allowClear
                    placeholder="渠道"
                    value={channelId}
                    onChange={setChannelId}
                    options={channels.map((item) => ({ value: item.id, label: item.name }))}
                  />
                  <Button onClick={() => void loadRecords(1)}>查询</Button>
                </Space>
                <Table<NotifyRecordVO>
                  rowKey="id"
                  loading={loading}
                  dataSource={records}
                  pagination={{
                    current,
                    pageSize: size,
                    total,
                    showSizeChanger: true,
                    onChange: (page, pageSize) => {
                      setCurrent(page);
                      setSize(pageSize);
                      void loadRecords(page, pageSize);
                    },
                  }}
                  columns={[
                    { title: "事件", width: 120, render: (_, row) => NOTIFY_EVENT[row.event] ?? row.event },
                    { title: "渠道", width: 100, render: (_, row) => NOTIFY_TYPE[row.channelType] ?? row.channelType },
                    { title: "状态", width: 100, render: (_, row) => <StatusTag map={NOTIFY_STATUS} value={row.status} /> },
                    { title: "重试", dataIndex: "retry", width: 70 },
                    { title: "错误", dataIndex: "errorMsg", ellipsis: true },
                    { title: "发送时间", dataIndex: "sentAt", width: 165 },
                    {
                      title: "操作",
                      width: 90,
                      render: (_, row) =>
                        can("thops:notify:resend") && (
                          <Button size="small" type="text" icon={<RotateCw size={14} />} onClick={() => void resend(row.id)} />
                        ),
                    },
                  ]}
                />
              </>
            ),
          },
        ]}
      />

      <Modal title={editing ? "编辑渠道" : "新增渠道"} open={open} onCancel={() => setOpen(false)} onOk={() => void submitChannel()} width={560}>
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item name="name" label="名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="type" label="类型" rules={[{ required: true }]}>
            <Select options={Object.entries(NOTIFY_TYPE).map(([value, label]) => ({ value: Number(value), label }))} />
          </Form.Item>
          <Form.Item name="sendMode" label="发送方式" rules={[{ required: true }]}>
            <Select
              options={[
                { value: 1, label: "群机器人" },
                { value: 2, label: "应用消息 / 工作通知" },
              ]}
            />
          </Form.Item>
          {sendMode === 1 && (
            <>
              <Form.Item
                name="webhook"
                label="Webhook 地址"
                rules={editing ? [] : [{ required: true, message: "请输入 webhook" }]}
                extra={editing ? "留空表示不修改" : undefined}
              >
                <Input />
              </Form.Item>
              <Form.Item name="secret" label="签名密钥" extra="留空表示不修改">
                <Input.Password />
              </Form.Item>
            </>
          )}
          {sendMode === 2 && (
            <>
              {channelType === 1 ? (
                <>
                  <Form.Item name={["config", "corpId"]} label="企业 ID" rules={[{ required: !editing }]}>
                    <Input placeholder="corpId" />
                  </Form.Item>
                  <Form.Item name={["config", "corpSecret"]} label="应用 Secret" rules={[{ required: !editing }]}>
                    <Input.Password placeholder="corpSecret" />
                  </Form.Item>
                </>
              ) : (
                <>
                  <Form.Item name={["config", "appKey"]} label="AppKey" rules={[{ required: !editing }]}>
                    <Input placeholder="appKey" />
                  </Form.Item>
                  <Form.Item name={["config", "appSecret"]} label="AppSecret" rules={[{ required: !editing }]}>
                    <Input.Password placeholder="appSecret" />
                  </Form.Item>
                </>
              )}
              <Form.Item name={["config", "agentId"]} label="AgentId" rules={[{ required: !editing }]}>
                <Input placeholder="agentId" />
              </Form.Item>
              <Form.Item name="targetMode" label="接收人来源">
                <Select
                  options={[
                    { value: 1, label: "手动填写 userid" },
                    { value: 2, label: "按应用成员角色" },
                  ]}
                />
              </Form.Item>
              {targetMode === 1 ? (
                <Form.Item
                  name="targetUser"
                  label="接收人"
                  rules={[{ required: true, message: "请输入接收人" }]}
                  extra={channelType === 1 ? "企微 userid，多个用 | 或逗号分隔" : "钉钉 userid，多个用逗号分隔"}
                >
                  <Input />
                </Form.Item>
              ) : (
                <>
                  <Form.Item name="appId" label="应用" rules={[{ required: true, message: "请选择应用" }]}>
                    <Select
                      showSearch
                      optionFilterProp="label"
                      options={apps.map((app) => ({ value: app.id, label: app.name }))}
                    />
                  </Form.Item>
                  <Form.Item name="memberRoles" label="成员角色" rules={[{ required: true, message: "请选择角色" }]}>
                    <Select
                      mode="multiple"
                      options={[
                        { value: "OWNER", label: "负责人" },
                        { value: "DEV", label: "开发" },
                        { value: "RELEASE", label: "发布经理" },
                      ]}
                    />
                  </Form.Item>
                </>
              )}
            </>
          )}
          <Form.Item name="envId" label="环境（留空表示全局）">
            <Select
              allowClear
              options={envs.map((item) => ({ value: item.id, label: `${item.name}（${ENV_TYPE[item.type]}）` }))}
            />
          </Form.Item>
          <Form.Item name="events" label="订阅事件（不选表示全部）">
            <Select
              mode="multiple"
              options={Object.entries(NOTIFY_EVENT).map(([value, label]) => ({ value: Number(value), label }))}
            />
          </Form.Item>
          <Form.Item name="enabled" label="启用">
            <Select options={[{ value: true, label: "启用" }, { value: false, label: "停用" }]} />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
