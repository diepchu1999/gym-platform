import { describe, expect, it } from "vitest";
import { checkinScanSchema } from "../features/checkin/api";
import { deniedReasonGuidance } from "./CheckinPage";

describe("check-in contract", () => {
  it("provides actionable guidance for every backend denied reason", () => {
    expect(Object.keys(deniedReasonGuidance)).toHaveLength(8);
    expect(deniedReasonGuidance.MEMBER_BLOCKED.action).not.toContain("BLACKLISTED");
  });

  it("accepts a denied scan without member identity", () => {
    expect(checkinScanSchema.parse({
      result: "DENIED",
      deniedReason: "QR_EXPIRED",
      checkinType: null,
      member: null
    }).member).toBeNull();
  });
});
