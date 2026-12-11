import { Tag } from "antd";
import type { StatusMeta } from "@/constants/devops";

export default function StatusTag({ map, value }: { map: Record<number, StatusMeta>; value?: number | null }) {
  if (value === undefined || value === null) {
    return <Tag>-</Tag>;
  }
  const meta = map[value] ?? { text: String(value), color: "default" };
  return <Tag color={meta.color}>{meta.text}</Tag>;
}
