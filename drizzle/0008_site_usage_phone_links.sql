CREATE TABLE `site_usage_phone_link_daily` (
	`day` text PRIMARY KEY NOT NULL,
	`n` integer DEFAULT 0 NOT NULL
);
--> statement-breakpoint
ALTER TABLE `transfers` ADD `opened` integer DEFAULT 0 NOT NULL;