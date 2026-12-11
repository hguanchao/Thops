import type { PipelineDefinition, StageDef } from "@/types/devops";

/** 保存前客户端校验，服务端 DefinitionValidator 仍是最终边界 */
export function validateDefinition(definition: PipelineDefinition): string[] {
  const errors: string[] = [];
  const stages = definition.stages ?? [];
  if (stages.length === 0) {
    return ["流水线至少需要一个阶段"];
  }
  const keys = new Set<string>();
  for (const stage of stages) {
    if (!/^[a-zA-Z][a-zA-Z0-9_-]{0,63}$/.test(stage.key)) {
      errors.push(`阶段标识不合法：${stage.key}`);
    }
    if (keys.has(stage.key)) {
      errors.push(`阶段标识重复：${stage.key}`);
    }
    keys.add(stage.key);
    if (![1, 2, 3, 4, 5, 6, 7, 8, 9, 10].includes(stage.type)) {
      errors.push(`阶段[${stage.name}]类型不合法`);
    }
    if (![1, 2].includes(stage.executor)) {
      errors.push(`阶段[${stage.name}]执行体不合法`);
    }
    if ([1, 2, 3, 4, 5, 6].includes(stage.type) && stage.executor !== 1) {
      errors.push(`阶段[${stage.name}]属于 CI 段，只能由 JENKINS 执行`);
    }
    if ([7, 8, 9, 10].includes(stage.type) && stage.executor !== 2) {
      errors.push(`阶段[${stage.name}]属于 CD 段，只能由 PLATFORM 执行`);
    }
    if ([7, 10].includes(stage.type) && !stage.envId) {
      errors.push(`阶段[${stage.name}]必须绑定环境`);
    }
    if (![9, 10].includes(stage.type) && (stage.tasks?.length ?? 0) === 0) {
      errors.push(`阶段[${stage.name}]至少需要一个任务`);
    }
  }
  for (const stage of stages) {
    for (const dependency of stage.dependsOn ?? []) {
      if (!keys.has(dependency)) {
        errors.push(`阶段[${stage.name}]依赖的阶段[${dependency}]不存在`);
      }
      if (dependency === stage.key) {
        errors.push(`阶段[${stage.name}]不能依赖自身`);
      }
    }
  }
  const roots = stages.filter((stage) => (stage.dependsOn ?? []).length === 0);
  if (roots.length !== 1) {
    errors.push(roots.length === 0 ? "缺少开始节点" : `只能有一个开始节点，当前为 ${roots.map((stage) => stage.name).join("、")}`);
  }
  if (roots.length === 1) {
    const reached = new Set<string>();
    const visiting = new Set<string>();
    const visit = (key: string): void => {
      if (visiting.has(key)) {
        errors.push(`阶段依赖存在环：${key}`);
        return;
      }
      if (reached.has(key)) {
        return;
      }
      visiting.add(key);
      for (const child of stages.filter((stage) => (stage.dependsOn ?? []).includes(key))) {
        visit(child.key);
      }
      visiting.delete(key);
      reached.add(key);
    };
    visit(roots[0].key);
    const isolated = stages.filter((stage) => !reached.has(stage.key)).map((stage) => stage.name);
    if (isolated.length > 0) {
      errors.push(`存在孤立阶段：${isolated.join("、")}`);
    }
  }
  return errors;
}

/** 阶段类型切换时给出默认任务，避免保存时才暴露空任务 */
export function defaultExecutor(type: number, current: number): number {
  if ([1, 2, 3, 4, 5, 6].includes(type)) {
    return 1;
  }
  if ([7, 8, 9, 10].includes(type)) {
    return 2;
  }
  return current;
}

export function sortStages(stages: StageDef[]): StageDef[] {
  return [...stages].sort((a, b) => a.key.localeCompare(b.key));
}
