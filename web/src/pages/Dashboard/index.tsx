import { useEffect, useState } from "react";
import { Card, Col, Empty, Row, Statistic, Table, Tag } from "antd";
import { Link } from "react-router-dom";
import { pageReleases, pageRuns, statList } from "@/api/devops";
import StatusTag from "@/components/StatusTag";
import { RELEASE_STATUS, RUN_STATUS, TRIGGER_TYPE } from "@/constants/devops";
import type { ReleaseVO, RunVO, StatVO } from "@/types/devops";
import { formatDuration } from "@/utils/format";

export default function DashboardPage() {
  const [stats, setStats] = useState<StatVO[]>([]);
  const [runs, setRuns] = useState<RunVO[]>([]);
  const [releases, setReleases] = useState<ReleaseVO[]>([]);

  useEffect(() => {
    void statList({ current: 1, size: 30 })
      .then(setStats)
      .catch(() => setStats([]));
    void pageRuns({ current: 1, size: 8 })
      .then((page) => setRuns(page.records))
      .catch(() => setRuns([]));
    void pageReleases({ current: 1, size: 6 })
      .then((page) => setReleases(page.records))
      .catch(() => setReleases([]));
  }, []);

  const total = stats.reduce((sum, item) => sum + item.total, 0);
  const success = stats.reduce((sum, item) => sum + item.success, 0);
  const releaseTotal = stats.reduce((sum, item) => sum + item.releaseTotal, 0);
  const releaseFail = stats.reduce((sum, item) => sum + item.releaseFail, 0);
  const successRate = total === 0 ? 0 : Math.round((success / total) * 1000) / 10;
  const releaseFailRate = releaseTotal === 0 ? 0 : Math.round((releaseFail / releaseTotal) * 1000) / 10;

  return (
    <>
      <h2 className="page-title">工作台</h2>
      <p className="page-desc">平台整体运行态：构建、发布与最新动态。</p>

      <Row gutter={16}>
        <Col xs={24} sm={12} lg={6}>
          <Card>
            <Statistic title="构建次数（近30天）" value={total} />
          </Card>
        </Col>
        <Col xs={24} sm={12} lg={6}>
          <Card>
            <Statistic title="构建成功率" value={successRate} suffix="%" />
          </Card>
        </Col>
        <Col xs={24} sm={12} lg={6}>
          <Card>
            <Statistic title="发布次数（近30天）" value={releaseTotal} />
          </Card>
        </Col>
        <Col xs={24} sm={12} lg={6}>
          <Card>
            <Statistic title="发布失败率" value={releaseFailRate} suffix="%" />
          </Card>
        </Col>
      </Row>

      <Row gutter={16} style={{ marginTop: 16 }}>
        <Col xs={24} xl={15}>
          <Card title="最近运行" extra={<Link to="/runs">全部运行</Link>}>
            <Table<RunVO>
              size="small"
              rowKey="id"
              pagination={false}
              dataSource={runs}
              locale={{ emptyText: <Empty description="暂无运行" /> }}
              columns={[
                {
                  title: "应用 / 流水线",
                  render: (_, row) => (
                    <Link to={`/runs/${row.id}`}>
                      {row.appName ?? row.appCode} · {row.pipelineName ?? row.pipelineCode}
                    </Link>
                  ),
                },
                { title: "分支", dataIndex: "branch", width: 130 },
                {
                  title: "触发",
                  width: 80,
                  render: (_, row) => TRIGGER_TYPE[row.triggerType] ?? row.triggerType,
                },
                {
                  title: "状态",
                  width: 100,
                  render: (_, row) => <StatusTag map={RUN_STATUS} value={row.status} />,
                },
                { title: "耗时", width: 90, render: (_, row) => formatDuration(row.duration) },
              ]}
            />
          </Card>
        </Col>
        <Col xs={24} xl={9}>
          <Card title="最近发布" extra={<Link to="/releases">全部发布</Link>}>
            <Table<ReleaseVO>
              size="small"
              rowKey="id"
              pagination={false}
              dataSource={releases}
              locale={{ emptyText: <Empty description="暂无发布" /> }}
              columns={[
                {
                  title: "发布单",
                  render: (_, row) => (
                    <Link to={`/releases/${row.id}`}>
                      {row.appName ?? row.appCode} · {row.envName ?? row.envCode}
                    </Link>
                  ),
                },
                { title: "制品", dataIndex: "artifactTag", width: 150 },
                {
                  title: "状态",
                  width: 100,
                  render: (_, row) => <StatusTag map={RELEASE_STATUS} value={row.status} />,
                },
              ]}
            />
          </Card>
        </Col>
      </Row>

      <Card style={{ marginTop: 16 }} title="平台边界">
        <Tag color="green">Jenkins 只做 CI 执行</Tag>
        <Tag color="blue">CD 由平台执行器完成</Tag>
        <Tag>制品是发布唯一入口</Tag>
        <Tag>审批单是状态唯一来源</Tag>
        <Tag>失败自动归因，仅给建议不执行动作</Tag>
      </Card>
    </>
  );
}
