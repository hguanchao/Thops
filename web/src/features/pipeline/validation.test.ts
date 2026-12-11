import { describe, expect, it } from "vitest";
import { validateDefinition } from "./validation";
import type { PipelineDefinition } from "@/types/devops";

function stage(key: string, type: number, executor: number, dependsOn: string[] = []) {
  return {
    key,
    name: key,
    type,
    executor,
    dependsOn,
    tasks: type === 9 || type === 10 ? [] : [{ key: "t1", plugin: "shell", with: {}, timeout: 300 }],
  };
}

function definition(stages: ReturnType<typeof stage>[]): PipelineDefinition {
  return { version: 1, variables: [], stages };
}

describe("validateDefinition", () => {
  it("正常串行流水线通过", () => {
    expect(validateDefinition(definition([stage("a", 1, 1), stage("b", 2, 1, ["a"])]))).toEqual([]);
  });

  it("拒绝环", () => {
    const errors = validateDefinition(
      definition([stage("a", 1, 1, ["b"]), stage("b", 2, 1, ["a"])]),
    );
    expect(errors.some((item) => item.includes("环") || item.includes("开始节点"))).toBe(true);
  });

  it("拒绝孤立阶段与多开始节点", () => {
    const errors = validateDefinition(
      definition([stage("a", 1, 1), stage("b", 2, 1), stage("c", 3, 1, ["a"])]),
    );
    expect(errors.some((item) => item.includes("开始节点"))).toBe(true);
  });

  it("静态扫描只能 JENKINS", () => {
    const errors = validateDefinition(definition([stage("q", 4, 2)]));
    expect(errors.some((item) => item.includes("JENKINS"))).toBe(true);
  });

  it("部署阶段必须绑定环境", () => {
    const errors = validateDefinition(definition([stage("d", 7, 2)]));
    expect(errors.some((item) => item.includes("绑定环境"))).toBe(true);
  });
});
