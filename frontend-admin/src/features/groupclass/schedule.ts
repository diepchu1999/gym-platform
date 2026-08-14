import type { ClassSession } from "./api";

const zone = "Asia/Ho_Chi_Minh";

export function mondayOfWeek(date: Date): Date {
  const parts = new Intl.DateTimeFormat("en-CA", {
    year: "numeric", month: "2-digit", day: "2-digit", weekday: "short", timeZone: zone
  }).formatToParts(date);
  const value = (type: Intl.DateTimeFormatPartTypes) => Number(parts.find((part) => part.type === type)?.value);
  const weekday = parts.find((part) => part.type === "weekday")?.value ?? "Mon";
  const weekdayIndex = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].indexOf(weekday);
  const localNoon = new Date(Date.UTC(value("year"), value("month") - 1, value("day"), 5));
  localNoon.setUTCDate(localNoon.getUTCDate() - Math.max(0, weekdayIndex));
  return localNoon;
}

export function addDays(date: Date, days: number): Date {
  const next = new Date(date);
  next.setUTCDate(next.getUTCDate() + days);
  return next;
}

export function weekRange(anchor: Date): { fromTime: string; toTime: string; days: Date[] } {
  const monday = mondayOfWeek(anchor);
  const nextMonday = addDays(monday, 7);
  const offset = "+07:00";
  const localIso = (date: Date) => `${date.toLocaleDateString("en-CA", { timeZone: zone })}T00:00:00${offset}`;
  return {
    fromTime: localIso(monday),
    toTime: localIso(nextMonday),
    days: Array.from({ length: 7 }, (_, index) => addDays(monday, index))
  };
}

export function sessionsForDay(sessions: ClassSession[], day: Date): ClassSession[] {
  const key = day.toLocaleDateString("en-CA", { timeZone: zone });
  return sessions.filter((session) =>
    new Date(session.startTime).toLocaleDateString("en-CA", { timeZone: zone }) === key
  );
}

export function noShowAvailable(startTime: string, now = new Date()): boolean {
  return now.getTime() >= new Date(startTime).getTime() + 30 * 60 * 1000;
}

export function restorationPrediction(startTime: string, now = new Date()): boolean {
  return new Date(startTime).getTime() - now.getTime() >= 10 * 60 * 60 * 1000;
}
