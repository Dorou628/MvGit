import { mkdir, readFile, rm, writeFile } from "node:fs/promises";
import path from "node:path";
import { DailySnapshot, HistoryEntry } from "../types.js";

interface SnapshotIndex {
  dates: string[];
}

const EMPTY_INDEX: SnapshotIndex = { dates: [] };

export interface SnapshotStore {
  saveSnapshot(snapshot: DailySnapshot): Promise<void>;
  getSnapshot(date: string): Promise<DailySnapshot | null>;
  getLatestSnapshot(): Promise<DailySnapshot | null>;
  listHistory(limit: number): Promise<HistoryEntry[]>;
  prune(maxDays: number): Promise<void>;
}

export class FileSnapshotStore implements SnapshotStore {
  private readonly snapshotDir: string;
  private readonly indexPath: string;

  constructor(private readonly rootDir: string) {
    this.snapshotDir = path.join(rootDir, "snapshots");
    this.indexPath = path.join(rootDir, "index.json");
  }

  async saveSnapshot(snapshot: DailySnapshot): Promise<void> {
    await mkdir(this.snapshotDir, { recursive: true });
    const snapshotPath = this.getSnapshotPath(snapshot.date);
    await writeFile(snapshotPath, JSON.stringify(snapshot, null, 2), "utf8");

    const index = await this.readIndex();
    const dates = Array.from(new Set([...index.dates.filter((date) => date !== snapshot.date), snapshot.date])).sort().reverse();
    await this.writeIndex({ dates });
  }

  async getSnapshot(date: string): Promise<DailySnapshot | null> {
    try {
      const raw = await readFile(this.getSnapshotPath(date), "utf8");
      return JSON.parse(raw) as DailySnapshot;
    } catch {
      return null;
    }
  }

  async getLatestSnapshot(): Promise<DailySnapshot | null> {
    const index = await this.readIndex();
    const latestDate = index.dates[0];
    if (!latestDate) {
      return null;
    }
    return this.getSnapshot(latestDate);
  }

  async listHistory(limit: number): Promise<HistoryEntry[]> {
    const index = await this.readIndex();
    const dates = index.dates.slice(0, limit);
    const snapshots = await Promise.all(dates.map((date) => this.getSnapshot(date)));

    return snapshots
      .filter((snapshot): snapshot is DailySnapshot => snapshot !== null)
      .map((snapshot) => ({
        date: snapshot.date,
        generatedAt: snapshot.generatedAt,
        stale: snapshot.stale,
        itemCount: snapshot.items.length
      }));
  }

  async prune(maxDays: number): Promise<void> {
    const index = await this.readIndex();
    const datesToKeep = index.dates.slice(0, maxDays);
    const datesToDelete = index.dates.slice(maxDays);

    await Promise.all(datesToDelete.map((date) => rm(this.getSnapshotPath(date), { force: true })));
    await this.writeIndex({ dates: datesToKeep });
  }

  private getSnapshotPath(date: string): string {
    return path.join(this.snapshotDir, `${date}.json`);
  }

  private async readIndex(): Promise<SnapshotIndex> {
    try {
      const raw = await readFile(this.indexPath, "utf8");
      return JSON.parse(raw) as SnapshotIndex;
    } catch {
      return EMPTY_INDEX;
    }
  }

  private async writeIndex(index: SnapshotIndex): Promise<void> {
    await mkdir(this.rootDir, { recursive: true });
    await writeFile(this.indexPath, JSON.stringify(index, null, 2), "utf8");
  }
}
