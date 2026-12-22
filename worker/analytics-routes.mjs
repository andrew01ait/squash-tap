/** The public marketing page only; HTML for private phone and room links is never counted. */
export function isPublicLanding(path) {
  return path === "/";
}

export function isAnalyticsRoute(path) {
  return path === "/admin" || path.startsWith("/admin/") ||
    path === "/usage/landing.js" || path === "/usage/analytics.js" || path === "/usage/event";
}

/** Only newly accepted app writes; neither paths nor Requests leave the router. */
export function acceptedExchangeCategory(path, method, status) {
  if (method !== "POST" || status !== 201) return null;
  const route = path.replace(/\/$/, "");
  if (route === "/api/transfer") return "phone-transfer";
  if (/^\/api\/transfer\/[a-f0-9]{32}\/incoming$/.test(route)) return "phone-transfer";
  if (route === "/api/live") return "live-share";
  if (route === "/api/rooms") return "referee-room";
  return null;
}

export function observeExchangeResponse(path, method, response, db, ctx, record) {
  const category = acceptedExchangeCategory(path, method, response.status);
  if (category) ctx.waitUntil(Promise.resolve().then(() => record(db, category)).catch(() => undefined));
  return response;
}
