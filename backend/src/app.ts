import { Hono } from "hono";
import { HTTPException } from "hono/http-exception";
import { loadConfig } from "./lib/env.js";
import { SnapshotService } from "./services/snapshot-service.js";

const app = new Hono();
const config = loadConfig();
const snapshotService = new SnapshotService(config);

app.get("/health", (c) => c.json({ ok: true }));

app.get("/api/v1/daily", async (c) => {
  const date = c.req.query("date");
  const snapshot = await snapshotService.getDaily(date);
  if (!snapshot) {
    throw new HTTPException(404, { message: "Snapshot not found" });
  }
  return c.json(snapshot);
});

app.get("/api/v1/history", async (c) => {
  const limit = Number(c.req.query("limit") || config.maxHistoryDays);
  const history = await snapshotService.getHistory(limit);
  return c.json({ items: history });
});

app.get("/api/internal/refresh", async (c) => {
  const authorization = c.req.header("authorization");
  if (config.cronSecret && authorization !== `Bearer ${config.cronSecret}`) {
    throw new HTTPException(401, { message: "Unauthorized" });
  }

  const snapshot = await snapshotService.refresh();
  return c.json(snapshot);
});

export default app;
