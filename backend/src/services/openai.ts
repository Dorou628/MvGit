import OpenAI from "openai";
import { z } from "zod";
import { ProjectSeed, RepoMetadata, SummaryFields } from "../types.js";

const summarySchema = z.object({
  summaryWhat: z.string().min(1),
  summaryWhyHot: z.string().min(1),
  summaryWhoFor: z.string().min(1)
});

function clipText(value: string, limit: number): string {
  return value.length <= limit ? value : `${value.slice(0, limit)}...`;
}

function createFallbackSummary(seed: ProjectSeed, metadata: RepoMetadata): SummaryFields {
  const description = seed.description || "这是一个近期在 GitHub 上走热的开源项目。";
  const language = seed.language ? `${seed.language} 技术栈` : "多种技术栈";
  const dailyStarsText = seed.dailyStars ? `，今日新增星标约 ${seed.dailyStars}` : "";

  return {
    summaryWhat: `项目聚焦于：${clipText(description, 120)}`,
    summaryWhyHot: `它登上当日趋势榜，说明社区近期对该方向关注度很高。当前仓库累计 ${metadata.stars} Stars${dailyStarsText}。`,
    summaryWhoFor: `适合关注 ${language}、开源趋势、工程实践或正在寻找同类方案的开发者。`
  };
}

export class LlmSummaryService {
  private readonly client: OpenAI | null;

  constructor(
    private readonly apiKey: string | undefined,
    private readonly baseUrl: string,
    private readonly model: string
  ) {
    this.client = apiKey
      ? new OpenAI({
          apiKey,
          baseURL: baseUrl
        })
      : null;
  }

  async summarize(seed: ProjectSeed, metadata: RepoMetadata): Promise<SummaryFields> {
    if (!this.client) {
      return createFallbackSummary(seed, metadata);
    }

    const prompt = [
      "请把这个 GitHub 热门项目总结成面向中文开发者的三段式摘要。",
      "你必须只输出 JSON，不要输出 Markdown，不要额外解释。",
      "JSON 字段必须只有：summaryWhat, summaryWhyHot, summaryWhoFor。",
      "每个字段使用自然、简洁的中文，长度控制在 1 到 2 句话。",
      "",
      `仓库：${seed.repoFullName}`,
      `原始描述：${seed.description || "无"}`,
      `语言：${seed.language || "未知"}`,
      `今日涨星：${seed.dailyStars ?? "未知"}`,
      `累计 Stars：${metadata.stars}`,
      `Forks：${metadata.forks}`,
      `README 摘要：${clipText(metadata.readmeExcerpt || "无", 2500)}`
    ].join("\n");

    for (let attempt = 0; attempt < 2; attempt += 1) {
      try {
        const response = await this.client.chat.completions.create({
          model: this.model,
          temperature: 0.3,
          response_format: { type: "json_object" },
          messages: [
            {
              role: "system",
              content: "你是一个帮助中文开发者理解 GitHub 热门项目的技术编辑。"
            },
            {
              role: "user",
              content: prompt
            }
          ]
        });

        const content = response.choices[0]?.message?.content?.trim();
        if (!content) {
          continue;
        }

        return summarySchema.parse(JSON.parse(content));
      } catch {
        if (attempt === 1) {
          break;
        }
      }
    }

    return createFallbackSummary(seed, metadata);
  }
}
