-- Allow users with any valid email address (Gmail, Outlook, college domains, etc.).
-- Users whose email domain does not match a specific college row are assigned to
-- this default community so existing college_id foreign keys and scoping keep working.
INSERT INTO colleges(name, email_domains)
VALUES ('CampusVibe', '{}')
ON CONFLICT (name) DO NOTHING;
