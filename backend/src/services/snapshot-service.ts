import { getTodayInTimeZone } from "../lib/date.js";
import { AppConfig, DailySnapshot, ProjectSeed, ProjectSummary } from "../types.js";
import { fetchRepoMetadata, fetchTrendingProjects } from "./github.js";
import { LlmSummaryService } from "./openai.js";
import { FileSnapshotStore, SnapshotStore } from "./storage.js";

export class SnapshotService {
  private readonly summaryService: LlmSummaryService;
  private readonly store: SnapshotStore;

  constructor(private readonly config: AppConfig) {
    this.summaryService = new LlmSummaryService(
      config.llmApiKey,
      config.llmBaseUrl,
      config.llmModel
    );
    this.store = new FileSnapshotStore(config.dataDir);
  }

  async refresh(date = getTodayInTimeZone(this.config.timeZone)): Promise<DailySnapshot> {
    try {
      const trending = await fetchTrendingProjects(this.config.topN);
      const items = await Promise.all(trending.map((seed) => this.buildProject(seed)));

      const snapshot: DailySnapshot = {
        date,
        generatedAt: new Date().toISOString(),
        source: "github-trending-daily",
        stale: false,
        items
      };

      await this.store.saveSnapshot(snapshot);
      await this.store.prune(this.config.maxHistoryDays);
      return snapshot;
    } catch (error) {
      const latest = await this.store.getLatestSnapshot();
      if (latest) {
        return {
          ...latest,
          stale: true,
          generatedAt: new Date().toISOString()
        };
      }
      throw error;
    }
  }

  async getDaily(date?: string): Promise<DailySnapshot | null> {
    if (date) {
      return this.store.getSnapshot(date);
    }

    const today = getTodayInTimeZone(this.config.timeZone);
    const todaySnapshot = await this.store.getSnapshot(today);
    if (todaySnapshot) {
      return todaySnapshot;
    }

    const latest = await this.store.getLatestSnapshot();
    return latest ? { ...latest, stale: true } : null;
  }

  async getHistory(limit: number): Promise<Awaited<ReturnType<SnapshotStore["listHistory"]>>> {
    return this.store.listHistory(limit);
  }

  private async buildProject(seed: ProjectSeed): Promise<ProjectSummary> {
    try {
      const metadata = await fetchRepoMetadata(seed.repoFullName, this.config.githubToken);
      const summary = await this.summaryService.summarize(seed, metadata);
      return {
        rank: seed.rank,
        repoFullName: seed.repoFullName,
        repoUrl: seed.repoUrl,
        description: seed.description,
        language: seed.language,
        stars: metadata.stars,
        forks: metadata.forks,
        readmeUrl: metadata.readmeUrl,
        summaryWhat: summary.summaryWhat,
        summaryWhyHot: summary.summaryWhyHot,
        summaryWhoFor: summary.summaryWhoFor
      };
    } catch {
      return {
        rank: seed.rank,
        repoFullName: seed.repoFullName,
        repoUrl: seed.repoUrl,
        description: seed.description,
        language: seed.language,
        stars: 0,
        forks: 0,
        readmeUrl: null,
        summaryWhat: "摘要生成失败，请稍后重试。",
        summaryWhyHot: "摘要生成失败，请稍后重试。",
        summaryWhoFor: "摘要生成失败，请稍后重试。"
      };
    }
  }
}
