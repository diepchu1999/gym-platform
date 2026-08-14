import { describe, expect, it } from "vitest";
import { mondayOfWeek, noShowAvailable, restorationPrediction, weekRange } from "./schedule";

describe("group-class schedule rules", () => {
  it("builds a Monday-to-Sunday week in the business time zone", () => {
    const monday = mondayOfWeek(new Date("2026-08-14T10:00:00+07:00"));
    const range = weekRange(monday);

    expect(range.days).toHaveLength(7);
    expect(range.fromTime).toContain("2026-08-10T00:00:00+07:00");
    expect(range.toTime).toContain("2026-08-17T00:00:00+07:00");
  });

  it("allows no-show only at or after the 30-minute deadline", () => {
    const start = "2026-08-14T10:00:00+07:00";

    expect(noShowAvailable(start, new Date("2026-08-14T10:29:59+07:00"))).toBe(false);
    expect(noShowAvailable(start, new Date("2026-08-14T10:30:00+07:00"))).toBe(true);
  });

  it("treats exactly ten hours before start as restoration eligible", () => {
    const start = "2026-08-15T10:00:00+07:00";

    expect(restorationPrediction(start, new Date("2026-08-15T00:00:00+07:00"))).toBe(true);
    expect(restorationPrediction(start, new Date("2026-08-15T00:00:01+07:00"))).toBe(false);
  });
});
