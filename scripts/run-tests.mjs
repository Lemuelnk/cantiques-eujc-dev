#!/usr/bin/env node
import {spawnSync} from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import esbuild from 'esbuild';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, '..');
const TESTS_DIR = path.join(ROOT, 'tests');

async function main() {
  if (!fs.existsSync(TESTS_DIR)) {
    console.error('[test] Dossier tests/ introuvable.');
    process.exitCode = 1;
    return;
  }

  const testFiles = fs
    .readdirSync(TESTS_DIR)
    .filter((f) => f.endsWith('.test.ts'))
    .sort()
    .map((f) => path.join(TESTS_DIR, f));

  if (testFiles.length === 0) {
    console.warn('[test] Aucun fichier *.test.ts trouvé.');
    return;
  }

  const outDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cantiques-eujc-tests-'));
  try {
    await esbuild.build({
      entryPoints: testFiles,
      outdir: outDir,
      bundle: true,
      platform: 'node',
      format: 'esm',
      target: 'node20',
      packages: 'external',
      outExtension: {'.js': '.mjs'},
      logLevel: 'silent',
    });

    const compiledFiles = fs
      .readdirSync(outDir)
      .filter((f) => f.endsWith('.mjs'))
      .sort()
      .map((f) => path.join(outDir, f));

    const res = spawnSync(process.execPath, ['--test', ...compiledFiles], {
      stdio: 'inherit',
      cwd: ROOT,
    });

    process.exitCode = res.status ?? 1;
  } finally {
    fs.rmSync(outDir, {recursive: true, force: true});
  }
}

main();
