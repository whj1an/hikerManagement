// SEG3102 Project. Mark Chen, 300354734

/**
 * Formatting shared by the hike pages. Times are shown, and entered, in the browser's local time
 * zone (the club's members are in Ottawa); the backend receives and returns ISO-8601 instants.
 */
const dateTime = new Intl.DateTimeFormat('en-CA', {
  weekday: 'short',
  month: 'short',
  day: 'numeric',
  year: 'numeric',
  hour: 'numeric',
  minute: '2-digit',
});

export function formatDateTime(iso: string): string {
  return dateTime.format(new Date(iso));
}

export function formatDuration(minutes: number): string {
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  if (hours === 0) return `${rest} min`;
  return rest === 0 ? `${hours} h` : `${hours} h ${rest} min`;
}

/** Value of an <input type="datetime-local"> (local time, no offset) to an ISO-8601 instant. */
export function localInputToIso(value: string): string {
  return new Date(value).toISOString();
}

/** A Date as the value of an <input type="datetime-local">, in local time. */
export function toLocalInput(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}
