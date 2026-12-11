import { Card, Col, Row, Statistic, Tag } from "antd";

const DECISIONS = [
  { label: "CI 执行", value: "Jenkins 共享库" },
  { label: "CD 执行", value: "平台执行器" },
  { label: "部署方式", value: "ssh / docker / k8s" },
  { label: "代码源", value: "GitHub / Gitee / GitLab" },
];

export default function DashboardPage() {
  return (
    <>
      <h2 className="page-title">工作台</h2>
      <p className="page-desc">平台骨架已就绪，业务模块（应用 / 流水线 / 运行 / 发布）待接入。</p>

      <Row gutter={16}>
        {DECISIONS.map((item) => (
          <Col key={item.label} xs={24} sm={12} lg={6}>
            <Card>
              <Statistic title={item.label} value={item.value} valueStyle={{ fontSize: 16 }} />
            </Card>
          </Col>
        ))}
      </Row>

      <Card style={{ marginTop: 16 }} title="当前技术栈">
        <Tag color="green">React 19</Tag>
        <Tag color="green">TypeScript 7</Tag>
        <Tag color="green">Vite 8</Tag>
        <Tag color="blue">Ant Design 6</Tag>
        <Tag color="blue">React Flow 13</Tag>
        <Tag>TanStack Query 5</Tag>
        <Tag>Zustand 5</Tag>
        <Tag>React Router 7</Tag>
        <Tag>CodeMirror 6</Tag>
      </Card>
    </>
  );
}
