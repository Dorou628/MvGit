import * as cheerio from "cheerio";
import { ProjectSeed, RepoMetadata } from "../types.js";

const GITHUB_API_BASE = "https://api.github.com";
const GITHUB_TRENDING_URL = "https://github.com/trending?since=daily";

interface GitHubRepoResponse {
  stargazers_count: number;
  forks_count: number;
  default_branch: string;
}

function buildHeaders(githubToken?: string): HeadersInit {
  return {
    "User-Agent": "mvgit-backend",
    Accept: "application/vnd.github+json",
    ...(githubToken ? { Authorization: `Bearer ${githubToken}` } : {})
  };
}

function parseDailyStars(rawText: string): number | null {
  const match = rawText.replaceAll(",", "").match(/(\d+)\s+stars\s+today/i);
  return match ? Number(match[1]) : null;
}

function normalizeText(value: string): string {
  return value.replace(/\s+/g, " ").trim();
}

export function parseTrendingHtml(html: string, topN: number): ProjectSeed[] {
  const $ = cheerio.load(html);
  const rows = $("article.Box-row").toArray().slice(0, topN);

  return rows.map((row, index) => {
    const element = $(row);
    const repoHref = element.find("h2 a").attr("href") ?? "";
    const repoFullName = repoHref.replace(/^\/+/, "").trim();
    const repoUrl = `https://github.com/${repoFullName}`;
    const description = normalizeText(element.find("p").text());
    const language = normalizeText(element.find("[itemprop='programmingLanguage']").text()) || null;
    const dailyStars = parseDailyStars(normalizeText(element.find("span.d-inline-block.float-sm-right").text()));

    return {
      rank: index + 1,
      repoFullName,
      repoUrl,
      description,
      language,
      dailyStars
    };
  });
}

export async function fetchTrendingProjects(topN: number): Promise<ProjectSeed[]> {
  const response = await fetch(GITHUB_TRENDING_URL, {
    headers: {
      "User-Agent": "mvgit-backend",
      Accept: "text/html"
    }
  });

  if (!response.ok) {
    throw new Error(`Trending request failed: ${response.status}`);
  }

  const html = await response.text();
  return parseTrendingHtml(html, topN);
}

export async function fetchRepoMetadata(repoFullName: string, githubToken?: string): Promise<RepoMetadata> {
  const repoResponse = await fetch(`${GITHUB_API_BASE}/repos/${repoFullName}`, {
    headers: buildHeaders(githubToken)
  });

  if (!repoResponse.ok) {
    throw new Error(`Repo request failed for ${repoFullName}: ${repoResponse.status}`);
  }

  const repo = (await repoResponse.json()) as GitHubRepoResponse;
  const [owner, name] = repoFullName.split("/");
  const readmeUrl = `https://raw.githubusercontent.com/${owner}/${name}/${repo.default_branch}/README.md`;

  let readmeExcerpt = "";
  try {
    const readmeResponse = await fetch(readmeUrl, {
      headers: {
        "User-Agent": "mvgit-backend"
      }
    });
    if (readmeResponse.ok) {
      const text = await readmeResponse.text();
      readmeExcerpt = text.slice(0, 4000).trim();
    }
  } catch {
    readmeExcerpt = "";
  }

  return {
    stars: repo.stargazers_count,
    forks: repo.forks_count,
    readmeUrl,
    readmeExcerpt
  };
}
