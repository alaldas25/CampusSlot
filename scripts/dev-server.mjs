import http from "node:http";
import fs from "node:fs";
import path from "node:path";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const apiHandler = require("../api/index.js");

const publicDir = path.join(process.cwd(), "public");

const MIME_MAP = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".png": "image/png",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".webp": "image/webp",
  ".svg": "image/svg+xml",
  ".ico": "image/x-icon"
};

export function createVercelLocalServer() {
  return http.createServer(async (req, res) => {
    const urlObj = new URL(req.url || "/", "http://127.0.0.1");
    const pathname = urlObj.pathname;

    if (pathname === "/api" || pathname.startsWith("/api/")) {
      await apiHandler(req, res);
      return;
    }

    if (req.method !== "GET" && req.method !== "HEAD") {
      res.statusCode = 405;
      res.setHeader("Content-Type", "text/plain; charset=utf-8");
      res.end("Method Not Allowed");
      return;
    }

    let relPath = pathname === "/" ? "index.html" : pathname.replace(/^\/+/, "");
    let fullPath = path.resolve(publicDir, relPath);

    if (!fullPath.startsWith(publicDir) || !fs.existsSync(fullPath) || !fs.statSync(fullPath).isFile()) {
      fullPath = path.join(publicDir, "index.html");
    }

    if (!fs.existsSync(fullPath)) {
      res.statusCode = 404;
      res.end("Not Found (run `node scripts/sync-public.mjs` first)");
      return;
    }

    const ext = path.extname(fullPath).toLowerCase();
    res.statusCode = 200;
    res.setHeader("Content-Type", MIME_MAP[ext] || "application/octet-stream");
    res.setHeader("Cache-Control", ext === ".png" || ext === ".jpg" || ext === ".jpeg" ? "public, max-age=3600" : "no-cache");

    if (req.method === "HEAD") {
      res.end();
      return;
    }
    fs.createReadStream(fullPath).pipe(res);
  });
}

if (import.meta.url === new URL(process.argv[1], "file://").href || process.argv[1]?.endsWith("dev-server.mjs")) {
  const port = Number(process.env.PORT || 3000);
  const server = createVercelLocalServer();
  server.listen(port, "127.0.0.1", () => {
    console.log(`CampusSlot Vercel-ready local preview listening on http://localhost:${port}`);
  });
}
