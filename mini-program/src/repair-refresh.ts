export async function refreshKeepingLast<T>(previous: T[], load: () => Promise<T[]>): Promise<{ items: T[]; error: boolean }> {
  try { return { items: await load(), error: false } }
  catch { return { items: previous, error: true } }
}
