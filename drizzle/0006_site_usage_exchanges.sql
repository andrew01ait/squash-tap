CREATE TABLE `site_usage_exchanges` (
	`day` text NOT NULL,
	`kind` text NOT NULL,
	`n` integer DEFAULT 0 NOT NULL,
	PRIMARY KEY(`day`, `kind`),
	CONSTRAINT "site_usage_exchanges_kind" CHECK("site_usage_exchanges"."kind" IN ('device-sync','contact-sync','online-turn','phone-transfer','live-share','referee-room'))
);
