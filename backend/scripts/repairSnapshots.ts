import { loadConfig } from "../src/lib/env.js";
import { fetchRepoMetadata } from "../src/services/github.js";
import { LlmSummaryService } from "../src/services/openai.js";
import { FileSnapshotStore } from "../src/services/storage.js";

async function main() {
  const config = loadConfig();
  const store = new FileSnapshotStore(config.dataDir);
  const summaryService = new LlmSummaryService(
    config.llmApiKey,
    config.llmBaseUrl,
    config.llmModel
  );

  const history = await store.listHistory(config.maxHistoryDays);

  for (const entry of history) {
    const snapshot = await store.getSnapshot(entry.date);
    if (!snapshot) {
      continue;
    }

    const repairedItems = await Promise.all(
      snapshot.items.map(async (item) => {
        const metadata = await fetchRepoMetadata(item.repoFullName, config.githubToken).catch(() => null);
        const summary = await summaryService.summarize(
          {
            rank: item.rank,
            repoFullName: item.repoFullName,
            repoUrl: item.repoUrl,
            description: item.description,
            language: item.language,
            dailyStars: null
          },
          {
            stars: item.stars,
            forks: item.forks,
            readmeUrl: metadata?.readmeUrl ?? item.readmeUrl,
            readmeExcerpt: metadata?.readmeExcerpt ?? ""
          }
        );

        return {
          ...item,
          readmeUrl: metadata?.readmeUrl ?? item.readmeUrl,
          summaryWhat: summary.summaryWhat,
          summaryWhyHot: summary.summaryWhyHot,
          summaryWhoFor: summary.summaryWhoFor
        };
      })
    );

    await store.saveSnapshot({
      ...snapshot,
      generatedAt: new Date().toISOString(),
      items: repairedItems
    });

    console.log(`Repaired snapshot ${snapshot.date}`);
  }
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
