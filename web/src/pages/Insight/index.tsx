import { useEffect, useState } from "react";
import { Button, Card, Col, Input, Row, Select, Space, Statistic, Table, Tabs, Tag } from "antd";
import { Download, RefreshCw } from "lucide-react";
import { aiStat, doraMetrics, exportAudit, exportStat, pageAudit, pageApps, statList } from "@/api/devops";
import { notifyError } from "@/api/request";
import { usePermission } from "@/hooks/usePermission";
import { AI_CATEGORY } from "@/constants/devops";
import type { AiStatVO, AppVO, AuditVO, DoraVO, StatVO } from "@/types/devops";

const DORA_GRADE_COLOR: Record<string, string> = {
  ELITE: "green", HIGH: "blue", MEDIUM: "orange", LOW: "red",
};
const DORA_GRADE_TEXT: Record<string, string> = {
  ELITE: "卓越", HIGH: "高效", MEDIUM: "中等", LOW: "待提升",
};
import { saveBlob } from "@/utils/format";

export default function InsightPage() {
  const { can } = usePermission();
  const [apps, setApps] = useState<AppVO[]>([]);
  const [appId, setAppId] = useState<string>();
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [stats, setStats] = useState<StatVO[]>([]);
  const [dora, setDora] = useState<DoraVO>();
  const [ai, setAi] = useState<AiStatVO>();
  const [audits, setAudits] = useState<AuditVO[]>([]);
  const [auditTotal, setAuditTotal] = useState(0);
  const [auditCurrent, setAuditCurrent] = useState(1);
  const [auditSize, setAuditSize] = useState(10);
  const [auditStart, setAuditStart] = useState("");
  const [auditEnd, setAuditEnd] = useState("");

  const loadStats = async () => {
    try {
      setStats(await statList({ current: 1, size: 100, appId, startDate: startDate || undefined, endDate: endDate || undefined }));
      setDora(await doraMetrics({ current: 1, size: 100, appId, startDate: startDate || undefined, endDate: endDate || undefined }));
      setAi(await aiStat());
    } catch (error) {
      notifyError(error);
    }
  };

  const loadAudits = async (page = auditCurrent, pageSize = auditSize) => {
    try {
      const data = await pageAudit({
        current: page,
        size: pageSize,
        startTime: auditStart || undefined,
        endTime: auditEnd || undefined,
      });
      setAudits(data.records);
      setAuditTotal(data.total);
    } catch (error) {
      notifyError(error);
    }
  };

  useEffect(() => {
    void loadStats();
    void loadAudits(1);
    void pageApps({ current: 1, size: 200 }).then((data) => setApps(data.records)).catch(() => setApps([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const downloadStats = async () => {
    try {
      saveBlob(await exportStat({ appId, startDate: startDate || undefined, endDate: endDate || undefined }), "构建统计.xlsx");
    } catch (error) {
      notifyError(error);
    }
  };

  const downloadAudit = async () => {
    try {
      saveBlob(await exportAudit({ startTime: auditStart || undefined, endTime: auditEnd || undefined }), "审计日志.xlsx");
    } catch (error) {
      notifyError(error);
    }
  };

  return (
    <>
      <h2 className="page-title">统计与审计</h2>
      <p className="page-desc">每日预聚合的构建/发布指标、DORA 趋势与操作审计。</p>

      <Tabs
        items={[
          {
            key: "stat",
            label: "构建与发布",
            children: (
              <>
                <Space style={{ marginBottom: 12 }} wrap>
                  <SelectApps value={appId} onChange={setAppId} apps={apps} />
                  <Input placeholder="开始日期 yyyy-MM-dd" value={startDate} onChange={(event) => setStartDate(event.target.value)} style={{ width: 180 }} />
                  <Input placeholder="结束日期 yyyy-MM-dd" value={endDate} onChange={(event) => setEndDate(event.target.value)} style={{ width: 180 }} />
                  <Button icon={<RefreshCw size={14} />} onClick={() => void loadStats()}>
                    查询
                  </Button>
                  {can("thops:insight:export") && (
                    <Button icon={<Download size={14} />} onClick={() => void downloadStats()}>
                      导出 Excel
                    </Button>
                  )}
                </Space>
                <Table<StatVO>
                  rowKey={(row) => `${row.statDate}-${row.appId}`}
                  dataSource={stats}
                  pagination={false}
                  columns={[
                    { title: "日期", dataIndex: "statDate", width: 120 },
                    { title: "应用", dataIndex: "appId", width: 180, render: (value: string) => apps.find((item) => item.id === value)?.name ?? value },
                    { title: "构建数", dataIndex: "total", width: 90 },
                    { title: "成功数", dataIndex: "success", width: 90 },
                    { title: "成功率", width: 90, render: (_, row) => `${Math.round(row.successRate * 100)}%` },
                    { title: "平均时长", width: 100, render: (_, row) => `${row.avgDuration}s` },
                    { title: "P95", width: 90, render: (_, row) => `${row.p95Duration}s` },
                    { title: "发布数", dataIndex: "releaseTotal", width: 90 },
                    { title: "发布失败率", width: 110, render: (_, row) => `${Math.round(row.releaseFailRate * 100)}%` },
                    { title: "发布平均耗时", width: 120, render: (_, row) => `${row.avgReleaseDuration}s` },
                    { title: "回滚", dataIndex: "rollback", width: 70 },
                  ]}
                />
              </>
            ),
          },
          {
            key: "dora",
            label: "DORA",
            children: dora ? (
              <>
                <div style={{ marginBottom: 12 }}>
                  <span style={{ marginRight: 8 }}>综合等级：</span>
                  <Tag color={DORA_GRADE_COLOR[dora.grade ?? "LOW"] ?? "default"}>
                    {DORA_GRADE_TEXT[dora.grade ?? "LOW"] ?? dora.grade ?? "LOW"}
                  </Tag>
                </div>
                <Row gutter={16}>
                  <Col span={6}>
                    <Card>
                      <Statistic title="部署频率（次/天）" value={dora.deployFrequency} />
                    </Card>
                  </Col>
                  <Col span={6}>
                    <Card>
                      <Statistic title="变更前置时间（小时）" value={dora.leadTimeHours} />
                    </Card>
                  </Col>
                  <Col span={6}>
                    <Card>
                      <Statistic title="变更失败率" value={dora.changeFailureRate} suffix="" />
                    </Card>
                  </Col>
                  <Col span={6}>
                    <Card>
                      <Statistic title="恢复时长（小时）" value={dora.recoveryHours} />
                    </Card>
                  </Col>
                </Row>
                <Row gutter={16} style={{ marginTop: 12 }}>
                  <Col span={8}>
                    <Card><Statistic title="恢复时长 P50(h)" value={dora.recoveryP50Hours} /></Card>
                  </Col>
                  <Col span={8}>
                    <Card><Statistic title="恢复时长 P95(h)" value={dora.recoveryP95Hours} /></Card>
                  </Col>
                  <Col span={8}>
                    <Card><Statistic title="前置时间 P95(h)" value={dora.leadTimeP95Hours} /></Card>
                  </Col>
                </Row>
                <Table
                  style={{ marginTop: 16 }}
                  rowKey="appId"
                  dataSource={dora.apps}
                  pagination={false}
                  size="small"
                  title={() => "按应用对比"}
                  columns={[
                    { title: "应用", dataIndex: "appName" },
                    { title: "部署频率(次/天)", dataIndex: "deployFrequency" },
                    { title: "前置时间(h)", dataIndex: "leadTimeHours" },
                    { title: "失败率", dataIndex: "changeFailureRate" },
                    { title: "恢复时长(h)", dataIndex: "recoveryHours" },
                  ]}
                />
                <Table
                  style={{ marginTop: 16 }}
                  rowKey="date"
                  dataSource={dora.trend}
                  pagination={false}
                  size="small"
                  columns={[
                    { title: "日期", dataIndex: "date", width: 130 },
                    { title: "部署频率", dataIndex: "deployFrequency" },
                    { title: "前置时间(h)", dataIndex: "leadTimeHours" },
                    { title: "失败率", dataIndex: "changeFailureRate" },
                    { title: "恢复时长(h)", dataIndex: "recoveryHours" },
                  ]}
                />
              </>
            ) : (
              <Card>暂无数据</Card>
            ),
          },
          {
            key: "ai",
            label: "AI 归因",
            children: ai ? (
              <Row gutter={16}>
                <Col span={8}>
                  <Card>
                    <Statistic title="归因总数" value={ai.total} />
                  </Card>
                </Col>
                <Col span={8}>
                  <Card>
                    <Statistic title="有用反馈" value={ai.useful} />
                  </Card>
                </Col>
                <Col span={8}>
                  <Card>
                    <Statistic title="采纳率" value={Math.round(ai.adoptionRate * 100)} suffix="%" />
                  </Card>
                </Col>
                <Col span={24} style={{ marginTop: 16 }}>
                  <Table
                    rowKey="category"
                    pagination={false}
                    dataSource={Object.entries(ai.categories ?? {}).map(([category, count]) => ({ category, count }))}
                    columns={[
                      { title: "根因分类", dataIndex: "category", render: (value: string) => AI_CATEGORY[Number(value)] ?? value },
                      { title: "数量", dataIndex: "count" },
                    ]}
                  />
                </Col>
              </Row>
            ) : (
              <Card>暂无数据</Card>
            ),
          },
          {
            key: "audit",
            label: "操作审计",
            children: (
              <>
                <Space style={{ marginBottom: 12 }} wrap>
                  <Input placeholder="开始时间 yyyy-MM-dd HH:mm:ss" value={auditStart} onChange={(event) => setAuditStart(event.target.value)} style={{ width: 220 }} />
                  <Input placeholder="结束时间 yyyy-MM-dd HH:mm:ss" value={auditEnd} onChange={(event) => setAuditEnd(event.target.value)} style={{ width: 220 }} />
                  <Button icon={<RefreshCw size={14} />} onClick={() => void loadAudits(1)}>
                    查询
                  </Button>
                  {can("thops:insight:export") && (
                    <Button icon={<Download size={14} />} onClick={() => void downloadAudit()}>
                      导出 Excel
                    </Button>
                  )}
                </Space>
                <Table<AuditVO>
                  rowKey="id"
                  dataSource={audits}
                  loading={false}
                  pagination={{
                    current: auditCurrent,
                    pageSize: auditSize,
                    total: auditTotal,
                    showSizeChanger: true,
                    onChange: (page, pageSize) => {
                      setAuditCurrent(page);
                      setAuditSize(pageSize);
                      void loadAudits(page, pageSize);
                    },
                  }}
                  columns={[
                    { title: "时间", dataIndex: "createTime", width: 165 },
                    { title: "用户", dataIndex: "userAccount", width: 120 },
                    { title: "动作", dataIndex: "action", width: 100 },
                    { title: "对象", dataIndex: "target", width: 110 },
                    { title: "对象id", dataIndex: "targetId", width: 160 },
                    { title: "变更前", dataIndex: "beforeValue", ellipsis: true },
                    { title: "变更后", dataIndex: "afterValue", ellipsis: true },
                    { title: "IP", dataIndex: "ip", width: 130 },
                  ]}
                />
              </>
            ),
          },
        ]}
      />
    </>
  );
}

function SelectApps({ value, onChange, apps }: { value?: string; onChange: (value?: string) => void; apps: AppVO[] }) {
  return (
    <Select
      style={{ width: 220 }}
      allowClear
      showSearch
      optionFilterProp="label"
      placeholder="应用"
      value={value}
      onChange={onChange}
      options={apps.map((item) => ({ value: item.id, label: `${item.name}（${item.code}）` }))}
    />
  );
}
