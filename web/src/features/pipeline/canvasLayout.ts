import { MarkerType, type Edge, type Node } from "@xyflow/react";
import type { PipelineDefinition, StageDef, VariableDef } from "@/types/devops";

export interface StageNodeData extends Record<string, unknown> {
  label: string;
  stage: StageDef;
}

export type StageNode = Node<StageNodeData>;

export const NODE_STYLE = {
  width: 190,
  padding: "10px 12px",
  border: "1px solid var(--th-brand)",
  borderRadius: 8,
  background: "var(--th-brand-weak)",
  fontSize: 13,
};

export const EDGE_STYLE = { markerEnd: { type: MarkerType.ArrowClosed } };

/** DSL → 画布节点；node.id = stage.key */
export function toNodes(definition: PipelineDefinition, labels: Record<number, string>): StageNode[] {
  return (definition.stages ?? []).map((stage, index) => ({
    id: stage.key,
    position: stage.position ?? { x: 80 + (index % 3) * 240, y: 80 + Math.floor(index / 3) * 130 },
    data: {
      label: `${labels[stage.type] ?? stage.type} · ${stage.name}`,
      stage,
    },
    style: NODE_STYLE,
  }));
}

/** dependsOn → 画布连线 */
export function toEdges(definition: PipelineDefinition): Edge[] {
  const edges: Edge[] = [];
  for (const stage of definition.stages ?? []) {
    for (const dependency of stage.dependsOn ?? []) {
      edges.push({
        id: `${dependency}->${stage.key}`,
        source: dependency,
        target: stage.key,
        ...EDGE_STYLE,
      });
    }
  }
  return edges;
}

/** 画布 → DSL；连线与节点位置写回阶段定义 */
export function toDefinition(
  nodes: StageNode[],
  edges: Edge[],
  variables: VariableDef[],
): PipelineDefinition {
  const stages = nodes.map((node) => ({
    ...node.data.stage,
    position: { x: node.position.x, y: node.position.y },
    dependsOn: edges.filter((edge) => edge.target === node.id).map((edge) => edge.source),
  }));
  return { version: 1, variables, stages };
}
