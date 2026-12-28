CREATE TABLE `site_usage_admin` (
	`id` integer PRIMARY KEY NOT NULL,
	`salt` text NOT NULL,
	`password_hash` text NOT NULL,
	`attempts` integer DEFAULT 0 NOT NULL,
	`attempt_window` integer DEFAULT 0 NOT NULL,
	CONSTRAINT "site_usage_admin_id" CHECK("site_usage_admin"."id"=1)
);
--> statement-breakpoint
CREATE TABLE `site_usage_android` (
	`day` text PRIMARY KEY NOT NULL,
	`active_users` integer NOT NULL,
	CONSTRAINT "site_usage_android_active_users" CHECK("site_usage_android"."active_users">=0)
);
--> statement-breakpoint
CREATE TABLE `site_usage_daily` (
	`day` text NOT NULL,
	`kind` text NOT NULL,
	`source` text NOT NULL,
	`country` text NOT NULL,
	`n` integer DEFAULT 0 NOT NULL,
	PRIMARY KEY(`day`, `kind`, `source`, `country`),
	CONSTRAINT "site_usage_daily_kind" CHECK("site_usage_daily"."kind" IN ('landing','pwa'))
);
--> statement-breakpoint
CREATE TABLE `site_usage_sessions` (
	`token_hash` text PRIMARY KEY NOT NULL,
	`expires` integer NOT NULL
);
