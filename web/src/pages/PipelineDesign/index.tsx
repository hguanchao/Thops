import { useCallback, type CSSProperties } from "react";
import { Button, Space, Tag } from "antd";
import { Plus } from "lucide-react";
import {
  addEdge,
  Background,
  Controls,
  MarkerType,
  MiniMap,
  ReactFlow,
  useEdgesState,
  useNodesState,
  type Connection,
  type Edge,
  type Node,
} from "@xyflow/react";
import "@xyflow/react/dist/style.css";

const NODE_STYLE: CSSProperties = {
  width: 176,
  padding: "10px 12px",
  border: "1px solid var(--th-brand)",
  borderRadius: 8,
  background: "var(--th-brand-weak)",
  fontSize: 13,
};

const INITIAL_NODES: Node[] = [
  { id: "start", position: { x: 20, y: 120 }, data: { label: "触发：push / MR / 手动" }, type: "input", style: NODE_STYLE },
  { id: "build", position: { x: 260, y: 120 }, data: { label: "构建 · mvn package" }, style: NODE_STYLE },
  { id: "image", position: { x: 500, y: 40 }, data: { label: "镜像 · 推送 Harbor" }, style: NODE_STYLE },
  { id: "smoke", position: { x: 500, y: 210 }, data: { label: "冒烟 · 回归用例" }, style: NODE_STYLE },
  { id: "deploy", position: { x: 740, y: 120 }, data: { label: "部署 · kubectl rollout" }, type: "output", style: NODE_STYLE },
];

const EDGE_STYLE = { markerEnd: { type: MarkerType.ArrowClosed } };

const INITIAL_EDGES: Edge[] = [
  { id: "e1", source: "start", target: "build", animated: true, ...EDGE_STYLE },
  { id: "e2", source: "build", target: "image", animated: true, ...EDGE_STYLE },
  { id: "e3", source: "build", target: "smoke", animated: true, ...EDGE_STYLE },
  { id: "e4", source: "image", target: "deploy", animated: true, ...EDGE_STYLE },
  { id: "e5", source: "smoke", target: "deploy", animated: true, ...EDGE_STYLE },
];

export default function PipelineDesignPage() {
  const [nodes, setNodes, onNodesChange] = useNodesState(INITIAL_NODES);
  const [edges, setEdges, onEdgesChange] = useEdgesState(INITIAL_EDGES);

  const onConnect = useCallback(
    (connection: Connection) => {
      setEdges((current) => addEdge({ ...connection, animated: true, ...EDGE_STYLE }, current));
    },
    [setEdges],
  );

  const addStage = () => {
    const index = nodes.length + 1;
    setNodes((current) => [
      ...current,
      {
        id: `stage-${index}`,
        position: { x: 260 + (index % 3) * 240, y: 320 + Math.floor(index / 3) * 110 },
        data: { label: `新阶段 ${index}` },
        style: NODE_STYLE,
      },
    ]);
  };

  return (
    <>
      <h2 className="page-title">流水线编排</h2>
      <p className="page-desc">
        编排画布基于 React Flow，节点即 stage、连线即依赖。<Tag color="green">画布为骨架示例</Tag>
      </p>
      <Space style={{ marginBottom: 12 }}>
        <Button type="primary" icon={<Plus size={14} />} onClick={addStage}>
          新增阶段
        </Button>
        <span style={{ color: "var(--th-text-muted)", fontSize: 12 }}>
          当前 {nodes.length} 个节点 / {edges.length} 条依赖
        </span>
      </Space>
      <div className="canvas-wrap">
        <ReactFlow
          nodes={nodes}
          edges={edges}
          onNodesChange={onNodesChange}
          onEdgesChange={onEdgesChange}
          onConnect={onConnect}
          fitView
          proOptions={{ hideAttribution: true }}
        >
          <Background gap={16} />
          <Controls showInteractive={false} />
          <MiniMap pannable zoomable />
        </ReactFlow>
      </div>
    </>
  );
}
