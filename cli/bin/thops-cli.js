#!/usr/bin/env node
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import archiver from 'archiver';

const [, , group, action, target, ...rest] = process.argv;
const BASE_URL = process.env.THOPS_URL || 'http://127.0.0.1:9100';
const TOKEN = process.env.THOPS_TOKEN || '';

function usage() {
  console.log(`用法：thops-cli plugin publish <插件目录>

环境变量：
  THOPS_URL    网关地址，默认 http://127.0.0.1:9100
  THOPS_TOKEN  登录令牌（Bearer）

插件目录须包含 meta.json，字段：
  code, name, version 必填；scope/category/stageTypes/description/
  paramSchema/image/remark 可选。`);
}

function fail(message) {
  console.error('错误：' + message);
  process.exitCode = 1;
}

function zipDirectory(dir, output, excludes) {
  return new Promise((resolve, reject) => {
    const stream = fs.createWriteStream(output);
    const archive = archiver('zip', { zlib: { level: 9 } });
    stream.on('close', resolve);
    archive.on('error', reject);
    archive.pipe(stream);
    archive.directory(dir, false, (entry) => {
      const relative = entry.name.replace(/\\/g, '/');
      if (excludes.some((item) => relative === item) || relative.endsWith('.zip')) {
        return false;
      }
      return entry;
    });
    archive.finalize();
  });
}

async function publish() {
  if (!target) {
    fail('请指定插件目录');
    return;
  }
  const dir = path.resolve(target);
  const metaPath = path.join(dir, 'meta.json');
  if (!fs.existsSync(metaPath)) {
    fail('插件目录缺少 meta.json');
    return;
  }
  let meta;
  try {
    meta = JSON.parse(fs.readFileSync(metaPath, 'utf8'));
  } catch (error) {
    fail('meta.json 不是合法 JSON：' + error.message);
    return;
  }
  for (const key of ['code', 'name', 'version']) {
    if (!meta[key] || typeof meta[key] !== 'string') {
      fail('meta.json 缺少必填字段 ' + key);
      return;
    }
  }
  const zipPath = path.join(os.tmpdir(), `thops-${meta.code}-${meta.version}-${Date.now()}.zip`);
  try {
    await zipDirectory(dir, zipPath, ['meta.json']);
    const form = new FormData();
    form.append('meta', JSON.stringify(meta));
    form.append('package', new Blob([fs.readFileSync(zipPath)]), `${meta.code}-${meta.version}.zip`);
    const headers = TOKEN ? { Authorization: 'Bearer ' + TOKEN } : {};
    const response = await fetch(`${BASE_URL}/thops-devops/plugin/publish`, {
      method: 'POST',
      headers,
      body: form,
    });
    const text = await response.text();
    if (!response.ok) {
      fail(`发布失败（HTTP ${response.status}）：${text}`);
      return;
    }
    console.log('发布成功：' + text);
  } catch (error) {
    fail('发布失败：' + error.message);
  } finally {
    if (fs.existsSync(zipPath)) {
      fs.unlinkSync(zipPath);
    }
  }
}

if (group === 'plugin' && action === 'publish') {
  await publish();
} else {
  usage();
}
