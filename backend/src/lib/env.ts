import path from "node:path";
import "dotenv/config";
import { AppConfig } from "../types.js";

function parseNumber(rawValue: string | undefined, fallback: number): number {
  const parsed = Number(rawValue);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : fallback;
}

export function loadConfig(): AppConfig {
  return {
    llmApiKey: process.env.DEEPSEEK_API_KEY || process.env.OPENAI_API_KEY || undefined,
    llmBaseUrl: process.env.LLM_BASE_URL || "https://api.deepseek.com",
    llmModel: process.env.LLM_MODEL || "deepseek-chat",
    githubToken: process.env.GITHUB_TOKEN || undefined,
    cronSecret: process.env.CRON_SECRET || undefined,
    port: parseNumber(process.env.PORT, 3000),
    timeZone: process.env.TIME_ZONE || "Asia/Shanghai",
    maxHistoryDays: parseNumber(process.env.MAX_HISTORY_DAYS, 30),
    topN: parseNumber(process.env.TOP_N, 10),
    dataDir: path.resolve(process.cwd(), process.env.DATA_DIR || "./data")
  };
}
