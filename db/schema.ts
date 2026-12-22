// Intentionally empty by default.
// Add Drizzle tables here when the site actually needs a database.
// See examples/d1/db/schema.ts for an opt-in example.
import { sqliteTable, text, integer, index, uniqueIndex, primaryKey, check } from "drizzle-orm/sqlite-core";
import { sql } from "drizzle-orm";
export const transfers = sqliteTable("transfers", {
  id: text("id").primaryKey(), ownerHash: text("owner_hash").notNull(), guestHash: text("guest_hash").notNull(),
  expiresAt: integer("expires_at").notNull(), incoming: integer("incoming").notNull().default(0),
  opened: integer("opened").notNull().default(0),
}, table => [index("transfers_expiry").on(table.expiresAt)]);
export const transferRates = sqliteTable("transfer_rates", {
  id: text("id").primaryKey(), count: integer("count").notNull(), expiresAt: integer("expires_at").notNull(),
});
export const liveGames = sqliteTable("live_games", {
  id: text("id").primaryKey(), ownerHash: text("owner_hash").notNull(), viewerHash: text("viewer_hash").notNull(),
  expiresAt: integer("expires_at").notNull(), activeExpiresAt: integer("active_expires_at"), revision: integer("revision").notNull(),
  cipher: text("cipher").notNull(), updatedAt: integer("updated_at").notNull(),
  chartCipher: text("chart_cipher"), chartExpiresAt: integer("chart_expires_at"),
}, table => [index("live_games_expiry").on(table.expiresAt)]);

export const matchRooms = sqliteTable("match_rooms", {
  id: text("id").primaryKey(),
  adminHash: text("admin_hash").notNull(), writerHash: text("writer_hash").notNull(), readerHash: text("reader_hash").notNull(),
  refereeInviteHash: text("referee_invite_hash"),
  codeHash: text("code_hash").notNull(), pairing: text("pairing").notNull(), watchJoin: integer("watch_join").notNull(),
  expiresAt: integer("expires_at").notNull(), revision: integer("revision").notNull(),
  cipher: text("cipher").notNull(), isFinal: integer("is_final").notNull(),
}, table => [uniqueIndex("match_rooms_code").on(table.codeHash), index("match_rooms_expiry").on(table.expiresAt)]);

export const roomMembers = sqliteTable("room_members", {
  id: text("id").primaryKey(),
  roomId: text("room_id").notNull().references(() => matchRooms.id, { onDelete: "cascade" }),
  tokenHash: text("token_hash").notNull(), role: text("role").notNull(),
  state: text("state").notNull(), seenAt: integer("seen_at").notNull(),
}, table => [uniqueIndex("room_member_token").on(table.roomId, table.tokenHash)]);

export const siteUsageDaily = sqliteTable("site_usage_daily", {
  day: text("day").notNull(),
  kind: text("kind").notNull(),
  source: text("source").notNull(),
  country: text("country").notNull(),
  n: integer("n").notNull().default(0),
}, table => [
  primaryKey({columns:[table.day,table.kind,table.source,table.country]}),
  check("site_usage_daily_kind", sql`${table.kind} IN ('landing','pwa')`),
]);

export const siteUsageAdmin = sqliteTable("site_usage_admin", {
  id: integer("id").primaryKey(),
  salt: text("salt").notNull(),
  passwordHash: text("password_hash").notNull(),
  attempts: integer("attempts").notNull().default(0),
  attemptWindow: integer("attempt_window").notNull().default(0),
}, table => [check("site_usage_admin_id", sql`${table.id}=1`)]);

export const siteUsageSessions = sqliteTable("site_usage_sessions", {
  tokenHash: text("token_hash").primaryKey().notNull(),
  expires: integer("expires").notNull(),
});

export const siteUsageAndroid = sqliteTable("site_usage_android", {
  day: text("day").primaryKey().notNull(),
  activeUsers: integer("active_users").notNull(),
}, table => [check("site_usage_android_active_users", sql`${table.activeUsers}>=0`)]);

export const siteUsageExchanges = sqliteTable("site_usage_exchanges", {
  day: text("day").notNull(),
  kind: text("kind").notNull(),
  n: integer("n").notNull().default(0),
}, table => [
  primaryKey({columns:[table.day,table.kind]}),
  check("site_usage_exchanges_kind", sql`${table.kind} IN ('device-sync','contact-sync','online-turn','phone-transfer','live-share','referee-room')`),
]);

export const siteUsageDeviceDaily = sqliteTable("site_usage_device_daily", {
  day: text("day").notNull(),
  kind: text("kind").notNull(),
  device: text("device").notNull(),
  n: integer("n").notNull().default(0),
}, table => [
  primaryKey({columns:[table.day,table.kind,table.device]}),
  check("site_usage_device_kind", sql`${table.kind} IN ('landing','pwa')`),
  check("site_usage_device_class", sql`${table.device} IN ('computer','phone','tablet','unknown')`),
]);


export const siteUsagePhoneLinkDaily = sqliteTable("site_usage_phone_link_daily", {
  day: text("day").primaryKey().notNull(),
  n: integer("n").notNull().default(0),
});
