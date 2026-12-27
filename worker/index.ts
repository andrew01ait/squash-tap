import handler from "vinext/server/fetch-handler";
import landingHtml from "../public/index.html?raw";
import releaseProperties from "../public/release.properties?raw";
import { handleTransfer } from "./relay.mjs";
import { archivedApkResponse } from "./apk-archive.mjs";
import { sourceDownloadAlias } from "./source-download.mjs";
import { handleRooms } from "./rooms.mjs";
import { handleLive } from "./live.mjs";
import { handleImprint, handleSupport } from "./imprint.mjs";
import { runWithConnectorBinding } from "../lib/connector-context";
import type { ConnectorBinding } from "../lib/connector-contract.mjs";
import { handleAnalytics, recordDataExchange } from "./site-analytics.mjs";
import { keepScoreInsights } from "./owner-insights.mjs";
import { isAnalyticsRoute, isPublicLanding, observeExchangeResponse } from "./analytics-routes.mjs";

const analytics = Object.freeze({
  name: "Keep Score",
  publicLanding: true,
  ownerEmailHash: "UNCONFIGURED",
  exchanges: ["phone-transfer", "live-share", "referee-room"],
  pwa: false,
  insights: keepScoreInsights,
  phoneLinkTimeline: true,
  // Keep the dashboard in the same navy, scoreboard blue, and sport colours as the public site.
  theme: {
    scheme: "dark",
    bg: "#080d17",
    panel: "#111e2d",
    line: "#29354a",
    ink: "#edf4fe",
    muted: "#acbbcf",
    accent: "#8ed3ff",
    blue: "#77c4ff",
    rose: "#ff7891",
    violet: "#c9a2ff",
    amber: "#ffd36e",
    orange: "#ffb377",
    lime: "#b4e775",
    onAccent: "#081b2b",
    radius: 18,
    controlRadius: 13,
    mark: "KS",
    kicker: "Wear OS · Private Statistik",
  },
});

const worker = {
  async fetch(request: Request, env: Cloudflare.Env, ctx: ExecutionContext<{ CONNECTORS?: ConnectorBinding }>) {
    const path = new URL(request.url).pathname;
    const archivedApk = archivedApkResponse(request, releaseProperties);
    if (archivedApk) return archivedApk;
    const sourceAlias = sourceDownloadAlias(request, releaseProperties);
    if (sourceAlias) return sourceAlias;
    if (isAnalyticsRoute(path)) {
      return (await handleAnalytics(request, env.DB, analytics)) ??
        new Response("Not found", { status: 404, headers: { "cache-control": "no-store" } });
    }
    if (isPublicLanding(path) && (request.method === "GET" || request.method === "HEAD")) {
      const response = new Response(request.method === "HEAD" ? null : landingHtml, {
        headers: {
          "content-type": "text/html;charset=utf-8",
          "cache-control": "max-age=0, must-revalidate",
        },
      });
      return response;
    }
    if (path === "/index.html" && (request.method === "GET" || request.method === "HEAD")) {
      const target = new URL(request.url);
      target.pathname = "/";
      return Response.redirect(target, 308);
    }
    if (path === "/support" || path === "/support/") return handleSupport(request, env);
    if (path === "/imprint" || path === "/imprint/") return handleImprint(request, env);
    if (import.meta.env.DEV && path.startsWith("/__transfer-preview")) return import("../web-test/browser-preview.mjs").then(m=>m.preview(request,env));
    const exchange = path.startsWith("/api/transfer") ? handleTransfer
      : path.startsWith("/api/live") ? handleLive
      : path.startsWith("/api/rooms") ? handleRooms : null;
    if (exchange) {
      const result = await exchange(request, env);
      return observeExchangeResponse(path, request.method, result, env.DB, ctx, recordDataExchange);
    }
    let binding = ctx.props?.CONNECTORS;
    // Local preview emulates the same request-scoped capability. This branch and
    // the auxiliary service binding are absent from production builds.
    if (import.meta.env.DEV && !binding && env.CONNECTORS) {
      const preview = env.CONNECTORS;
      const expiresAt = Date.now() + 60_000;
      binding = {
        async getContext() {
          if (Date.now() >= expiresAt) return { status: "request_context_expired" };
          return preview.getContext?.() ?? { status: "binding_unavailable" };
        },
        async invoke(connectorId, actionName, args) {
          if (Date.now() >= expiresAt) {
            return { status: "request_context_expired", message: "This request has expired. Please try again." };
          }
          return preview.invoke(connectorId, actionName, args);
        },
      };
    }
    return runWithConnectorBinding(binding, () => handler.fetch(request, env, ctx));
  },
};

export default worker;
