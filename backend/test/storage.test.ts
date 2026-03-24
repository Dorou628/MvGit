import { mkdtemp } from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import { describe, expect, it } from "vitest";
import { FileSnapshotStore } from "../src/services/storage.js";

describe("FileSnapshotStore", () => {
  it("prunes snapshots beyond the retention window", async () => {
    const dir = await mkdtemp(path.join(os.tmpdir(), "mvgit-"));
    const store = new FileSnapshotStore(dir);

    for (const date of ["2026-03-20", "2026-03-21", "2026-03-22"]) {
      await store.saveSnapshot({
        date,
        generatedAt: `${date}T00:00:00.000Z`,
        source: "github-trending-daily",
        stale: false,
        items: []
      });
    }

    await store.prune(2);

    const history = await store.listHistory(10);
    expect(history.map((item) => item.date)).toEqual(["2026-03-22", "2026-03-21"]);
  });
});
