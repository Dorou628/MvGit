import { describe, expect, it } from "vitest";
import { parseTrendingHtml } from "../src/services/github.js";

describe("parseTrendingHtml", () => {
  it("extracts the top projects from GitHub Trending HTML", () => {
    const html = `
      <article class="Box-row">
        <h2><a href="/openai/openai-node"> openai / openai-node </a></h2>
        <p> Official JavaScript library for the OpenAI API. </p>
        <span itemprop="programmingLanguage">TypeScript</span>
        <span class="d-inline-block float-sm-right">1,234 stars today</span>
      </article>
      <article class="Box-row">
        <h2><a href="/vercel/next.js"> vercel / next.js </a></h2>
        <p> The React Framework. </p>
        <span itemprop="programmingLanguage">JavaScript</span>
        <span class="d-inline-block float-sm-right">999 stars today</span>
      </article>
    `;

    const projects = parseTrendingHtml(html, 1);

    expect(projects).toHaveLength(1);
    expect(projects[0]).toMatchObject({
      rank: 1,
      repoFullName: "openai/openai-node",
      repoUrl: "https://github.com/openai/openai-node",
      description: "Official JavaScript library for the OpenAI API.",
      language: "TypeScript",
      dailyStars: 1234
    });
  });
});
