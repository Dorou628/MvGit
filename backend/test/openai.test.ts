import { describe, expect, it } from "vitest";
import { LlmSummaryService } from "../src/services/openai.js";

describe("LlmSummaryService", () => {
  it("falls back to a deterministic summary when no API key is configured", async () => {
    const service = new LlmSummaryService(undefined, "https://api.deepseek.com", "deepseek-chat");
    const summary = await service.summarize(
      {
        rank: 1,
        repoFullName: "owner/repo",
        repoUrl: "https://github.com/owner/repo",
        description: "A powerful AI toolkit",
        language: "TypeScript",
        dailyStars: 42
      },
      {
        stars: 999,
        forks: 123,
        readmeUrl: "https://example.com/readme",
        readmeExcerpt: "README excerpt"
      }
    );

    expect(summary.summaryWhat).toContain("A powerful AI toolkit");
    expect(summary.summaryWhyHot).toContain("999");
    expect(summary.summaryWhoFor).toContain("TypeScript");
  });
});
