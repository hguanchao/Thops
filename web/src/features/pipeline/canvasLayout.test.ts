import { describe, expect, it } from "vitest";
import { toDefinition, toEdges, toNodes } from "./canvasLayout";
import type { PipelineDefinition } from "@/types/devops";

const definition: PipelineDefinition = {
  version: 1,
  variables: [{ key: "JAVA_OPTS", value: "-Xmx1g", secret: false }],
  stages: [
    {
      key: "checkout",
      name: "拉代码",
      type: 1,
      executor: 1,
      dependsOn: [],
      position: { x: 10, y: 20 },
      tasks: [{ key: "t1", plugin: "git-checkout", with: {}, timeout: 300 }],
    },
    {
      key: "build",
      name: "构建",
      type: 2,
      executor: 1,
      dependsOn: ["checkout"],
      position: { x: 200, y: 20 },
      tasks: [{ key: "t1", plugin: "maven-build", with: { goal: "package" }, timeout: 600 }],
    },
  ],
};

describe("canvasLayout", () => {
  it("DSL → 画布 → DSL 幂等", () => {
    const nodes = toNodes(definition, { 1: "拉代码", 2: "构建" });
    const edges = toEdges(definition);
    const roundTrip = toDefinition(nodes, edges, definition.variables);
    expect(roundTrip.stages).toEqual(definition.stages);
    expect(roundTrip.variables).toEqual(definition.variables);
  });

  it("连线即依赖", () => {
    const nodes = toNodes(definition, { 1: "拉代码", 2: "构建" });
    const edges = toEdges(definition);
    expect(edges).toHaveLength(1);
    expect(edges[0]).toMatchObject({ source: "checkout", target: "build" });
    const roundTrip = toDefinition(nodes, edges, []);
    expect(roundTrip.stages[1].dependsOn).toEqual(["checkout"]);
  });
});
