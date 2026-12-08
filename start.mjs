#!/usr/bin/env node
// Rentigo one-command launcher:  npm start
// Starts the Spring Boot API (embedded PostgreSQL, no Docker needed) and the Vite web app.
import { spawn, spawnSync, execSync } from 'node:child_process';
import { existsSync, mkdirSync, createWriteStream, readdirSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import https from 'node:https';
import http from 'node:http';

const ROOT = dirname(fileURLToPath(import.meta.url));
const API_DIR = join(ROOT, 'services', 'api');
const WEB_DIR = join(ROOT, 'apps', 'web');
const TOOLS = join(ROOT, '.tools');
const IS_WIN = process.platform === 'win32';
const MAVEN_VERSION = '3.9.9';
const API_PORT = process.env.SERVER_PORT || '8080';

const log = (m) => console.log(`\x1b[36m[rentigo]\x1b[0m ${m}`);
const fail = (m) => { console.error(`\x1b[31m[rentigo] ${m}\x1b[0m`); process.exit(1); };

function run(cmd, args, opts = {}) {
  return spawnSync(cmd, args, { stdio: 'inherit', shell: IS_WIN, ...opts });
}
function has(cmd, args = ['--version']) {
  const r = spawnSync(cmd, args, { stdio: 'ignore', shell: IS_WIN });
  return r.status === 0;
}

// ---- 1. prerequisites -------------------------------------------------------
const nodeMajor = Number(process.versions.node.split('.')[0]);
if (nodeMajor < 18) fail(`Node 18+ required (found ${process.versions.node}).`);

let javaMajor = 0;
try {
  const out = spawnSync('java', ['-version'], { encoding: 'utf8', shell: IS_WIN });
  const m = /version "(\d+)(?:\.(\d+))?/.exec((out.stderr || '') + (out.stdout || ''));
  if (m) javaMajor = m[1] === '1' ? Number(m[2]) : Number(m[1]);
} catch { /* handled below */ }
if (javaMajor < 17) fail('Java 17+ (JDK) is required. Install one from https://adoptium.net and re-run `npm start`.');

// ---- 2. Maven (use system one, else download a local copy) ------------------
function findLocalMaven() {
  if (!existsSync(TOOLS)) return null;
  const dir = readdirSync(TOOLS).find((d) => d.startsWith('apache-maven-'));
  if (!dir) return null;
  const bin = join(TOOLS, dir, 'bin', IS_WIN ? 'mvn.cmd' : 'mvn');
  return existsSync(bin) ? bin : null;
}
function download(url, dest) {
  return new Promise((resolve, reject) => {
    const get = (u, hops = 0) => {
      if (hops > 5) return reject(new Error('Too many redirects'));
      https.get(u, (res) => {
        if (res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
          res.resume();
          return get(new URL(res.headers.location, u).toString(), hops + 1);
        }
        if (res.statusCode !== 200) return reject(new Error(`HTTP ${res.statusCode} for ${u}`));
        const f = createWriteStream(dest);
        res.pipe(f);
        f.on('finish', () => f.close(resolve));
        f.on('error', reject);
      }).on('error', reject);
    };
    get(url);
  });
}
async function ensureMaven() {
  if (has('mvn', ['-v'])) return 'mvn';
  const local = findLocalMaven();
  if (local) return local;
  log(`Maven not found - downloading Apache Maven ${MAVEN_VERSION} (one time)...`);
  mkdirSync(TOOLS, { recursive: true });
  const zip = join(TOOLS, 'maven.zip');
  const url = `https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.zip`;
  try { await download(url, zip); } catch (e) {
    fail(`Could not download Maven (${e.message}). Install Maven from https://maven.apache.org/download.cgi and re-run.`);
  }
  const x = IS_WIN
    ? spawnSync('tar', ['-xf', zip, '-C', TOOLS], { stdio: 'inherit' })
    : spawnSync('unzip', ['-q', '-o', zip, '-d', TOOLS], { stdio: 'inherit' });
  if (x.status !== 0) fail('Could not extract Maven. Install Maven manually and re-run.');
  const bin = findLocalMaven();
  if (!bin) fail('Maven extraction failed.');
  if (!IS_WIN) spawnSync('chmod', ['+x', bin]);
  return bin;
}

// ---- 3. frontend deps -------------------------------------------------------
if (!existsSync(join(WEB_DIR, 'node_modules'))) {
  log('Installing web dependencies (one time)...');
  const r = run('npm', ['install', '--no-audit', '--no-fund'], { cwd: WEB_DIR });
  if (r.status !== 0) fail('npm install failed in apps/web.');
}

const mvn = await ensureMaven();

// ---- 4. start both processes -----------------------------------------------
const children = [];
function start(name, cmd, args, opts) {
  const p = spawn(cmd, args, { stdio: 'inherit', shell: IS_WIN, ...opts });
  p.on('exit', (code) => {
    if (!shuttingDown) { console.error(`\x1b[31m[rentigo] ${name} exited (code ${code}). Stopping.\x1b[0m`); shutdown(code || 1); }
  });
  children.push(p);
  return p;
}
let shuttingDown = false;
function shutdown(code = 0) {
  shuttingDown = true;
  for (const c of children) {
    try {
      if (IS_WIN) execSync(`taskkill /pid ${c.pid} /T /F`, { stdio: 'ignore' });
      else c.kill('SIGTERM');
    } catch { /* already gone */ }
  }
  setTimeout(() => process.exit(code), 300);
}
process.on('SIGINT', () => shutdown(0));
process.on('SIGTERM', () => shutdown(0));

log('Starting API (embedded PostgreSQL + Flyway migrations). First run downloads dependencies - please wait...');
start('api', mvn, ['-B', 'spring-boot:run', '-Dspring-boot.run.profiles=local'], {
  cwd: API_DIR,
  env: { ...process.env, SERVER_PORT: API_PORT },
});

function waitForApi(tries = 600) {
  return new Promise((resolve, reject) => {
    const attempt = (n) => {
      const req = http.get(`http://localhost:${API_PORT}/api/v1/health`, (res) => {
        res.resume();
        res.statusCode === 200 ? resolve() : retry(n);
      });
      req.on('error', () => retry(n));
      req.setTimeout(2000, () => req.destroy());
    };
    const retry = (n) => (n <= 0 ? reject(new Error('API did not become healthy in time')) : setTimeout(() => attempt(n - 1), 1000));
    attempt(tries);
  });
}

try { await waitForApi(); } catch (e) { fail(e.message); }
log('API is up. Starting web app...');
start('web', 'npm', ['run', 'dev', '--', '--host', 'localhost'], { cwd: WEB_DIR });

setTimeout(() => {
  console.log(`
\x1b[32m  Rentigo is running\x1b[0m
  Web app : http://localhost:5173
  API     : http://localhost:${API_PORT}/api/v1/health
  Swagger : http://localhost:${API_PORT}/swagger-ui.html

  Demo logins:  admin@rentigo.com / admin123
                owner@rentigo.com / owner123
                customer@rentigo.com / customer123
  Press Ctrl+C to stop.
`);
}, 2500);
