-- Demo users and tickets for local development ONLY.
-- This location is excluded in the "prod" profile (see application-prod.yml).
-- Passwords: demo-customer-pass, demo-agent-pass, demo-admin-pass

insert into app_users (email, display_name, password_hash, role) values
 ('carla@customer.example', 'Carla Customer', '{bcrypt}$2a$10$7jbYVxjSj2dMr2qguZ3MT.kpXtBPTT99EIONzyQlyvAlYYU3v0cGK', 'CUSTOMER'),
 ('arjun@supporthub.example', 'Arjun Agent', '{bcrypt}$2a$10$RzNTukKxkngrF5xtx67PA.1AYcDHlxdcq0OVcQDWkev1VlRlBvYwq', 'AGENT'),
 ('ada@supporthub.example', 'Ada Admin', '{bcrypt}$2a$10$S8NSoQzN1ybxq8CEU6AWweKX/9XkztZlLSmgVuMuxQfZ3urWiF5O6', 'ADMIN');

insert into tickets (subject, description, priority, category, status, requester_email, created_at, updated_at, created_by) values
 ('Cannot download March invoice', 'The download button on the billing page shows a spinner forever.', 'MEDIUM', 'BILLING', 'OPEN', 'carla@customer.example', current_timestamp, current_timestamp, 'carla@customer.example'),
 ('Dashboard is down for our whole team', 'Since 09:00 every user in our company gets a 502 error on the dashboard.', 'URGENT', 'TECHNICAL', 'OPEN', 'carla@customer.example', current_timestamp, current_timestamp, 'carla@customer.example'),
 ('Please add dark mode', 'Our support staff work night shifts and would love a dark theme.', 'LOW', 'FEATURE_REQUEST', 'OPEN', 'carla@customer.example', current_timestamp, current_timestamp, 'carla@customer.example');
