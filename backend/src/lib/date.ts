export function getDateParts(timeZone: string, date = new Date()): {
  year: string;
  month: string;
  day: string;
} {
  const formatter = new Intl.DateTimeFormat("en-CA", {
    timeZone,
    year: "numeric",
    month: "2-digit",
    day: "2-digit"
  });

  const parts = formatter.formatToParts(date);
  const year = parts.find((part) => part.type === "year")?.value ?? "1970";
  const month = parts.find((part) => part.type === "month")?.value ?? "01";
  const day = parts.find((part) => part.type === "day")?.value ?? "01";

  return { year, month, day };
}

export function getTodayInTimeZone(timeZone: string, date = new Date()): string {
  const parts = getDateParts(timeZone, date);
  return `${parts.year}-${parts.month}-${parts.day}`;
}
