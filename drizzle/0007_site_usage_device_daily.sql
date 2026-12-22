CREATE TABLE `site_usage_device_daily` (
	`day` text NOT NULL,
	`kind` text NOT NULL,
	`device` text NOT NULL,
	`n` integer DEFAULT 0 NOT NULL,
	PRIMARY KEY(`day`, `kind`, `device`),
	CONSTRAINT "site_usage_device_kind" CHECK("site_usage_device_daily"."kind" IN ('landing','pwa')),
	CONSTRAINT "site_usage_device_class" CHECK("site_usage_device_daily"."device" IN ('computer','phone','tablet','unknown'))
);
