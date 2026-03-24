export interface SummaryFields {
  summaryWhat: string;
  summaryWhyHot: string;
  summaryWhoFor: string;
}

export interface ProjectSeed {
  rank: number;
  repoFullName: string;
  repoUrl: string;
  description: string;
  language: string | null;
  dailyStars: number | null;
}

export interface RepoMetadata {
  stars: number;
  forks: number;
  readmeUrl: string | null;
  readmeExcerpt: string;
}

export interface ProjectSummary extends SummaryFields {
  rank: number;
  repoFullName: string;
  repoUrl: string;
  description: string;
  language: string | null;
  stars: number;
  forks: number;
  readmeUrl: string | null;
}

export interface DailySnapshot {
  date: string;
  generatedAt: string;
  source: "github-trending-daily";
  stale: boolean;
  items: ProjectSummary[];
}

export interface HistoryEntry {
  date: string;
  generatedAt: string;
  stale: boolean;
  itemCount: number;
}

export interface AppConfig {
  llmApiKey?: string;
  llmBaseUrl: string;
  llmModel: string;
  githubToken?: string;
  cronSecret?: string;
  port: number;
  timeZone: string;
  maxHistoryDays: number;
  topN: number;
  dataDir: string;
}
