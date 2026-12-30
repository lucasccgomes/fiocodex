create table if not exists config(id integer primary key check(id=1), paused boolean not null default true);
insert into config(id) values (1) on conflict do nothing;
create table if not exists pairing(hash text primary key, expires_at timestamptz not null);
create table if not exists attempts (epoch bigint primary key, n int not null);
create table if not exists devices(id uuid primary key default gen_random_uuid(), name text not null, hash text unique not null, expires_at timestamptz not null, revoked boolean not null default false);
create table if not exists categories(id uuid primary key default gen_random_uuid(), name text not null, parent text not null default '', muted boolean not null default false, archived boolean not null default false, unique(parent,name));
create table if not exists items(id uuid primary key default gen_random_uuid(), category text not null, subcategory text not null, title text not null, model text not null, status text not null, version integer not null default 1, updated_at timestamptz not null default now());
create table if not exists versions(item_id uuid references items, version integer, content jsonb not null, digest text not null, primary key(item_id,version));
create table if not exists messages(id uuid primary key default gen_random_uuid(),item_id uuid not null references items, body text not null, author text not null, created_at timestamptz not null default now());
create table if not exists decisions(request_id uuid primary key, item_id uuid not null, version int not null, device_id uuid not null references devices, payload jsonb not null, unique(item_id,version), foreign key(item_id,version) references versions);
create table if not exists jobs(id uuid primary key default gen_random_uuid(),item_id uuid not null,version int not null,kind text not null,status text not null default 'queued',unique(item_id,version,kind),foreign key(item_id,version) references versions);
create table if not exists events(seq bigint generated always as identity primary key,id uuid unique default gen_random_uuid(),item_id uuid references items,kind text not null,version int,created_at timestamptz not null default now());
create table if not exists usage(model text not null,project text not null,tokens bigint check(tokens>=0),created_at timestamptz not null default now());
create table if not exists providers(model text primary key, status text not null, quota_percent real check(quota_percent between 0 and 100),reset_at timestamptz, updated_at timestamptz not null default now());
create table if not exists router_totals(day date primary key, calls bigint not null check(calls>=0), tokens bigint not null check(tokens>=0));
create table if not exists attachments (
    digest text primary key check (digest ~ '^[0-9a-f]{64}$'),
    data bytea not null check (octet_length(data) between 1 and 8388608)
);
create table if not exists preview_refs(ref text primary key, item_id uuid unique not null references items);
create table if not exists panel_quotas (
    model text primary key,
    quota_percent double precision not null check(quota_percent between 0 and 100),
    reset_at timestamptz,
    updated_at timestamptz not null default now()
);
alter table panel_quotas add column if not exists free_used bigint;
alter table panel_quotas add column if not exists free_limit bigint;
create table if not exists deliveries (
 ref text primary key, item_id uuid unique not null references items,
 kind text not null, starts timestamptz not null, expires timestamptz not null,
 reserved_at timestamptz, result text, check (starts < expires)
);
create table if not exists delivery_settings (
 id integer primary key check(id=1), project text not null
);
create table if not exists continuations (
 item_id uuid not null, version int not null,
 started_at timestamptz, finished_at timestamptz, notified_at timestamptz,
 output text,
 primary key(item_id,version),
 foreign key(item_id,version) references decisions(item_id,version)
);

-- Internal diagnostics are distinct from approvals and delivery reservations.
create table if not exists failure_reviews (
 id uuid primary key default gen_random_uuid(),
 notice uuid not null references deliveries(item_id),
 message_id uuid unique not null references messages(id),
 fingerprint text not null,
 intent text not null check(intent in ('diagnose','gemini','retry','retry_gemini')),
 created_at timestamptz not null default now(),
 claimed_at timestamptz,
 closed_at timestamptz,
 cancelled boolean not null default false,
 unique(notice,fingerprint)
);
create table if not exists delivery_retries (
 original uuid not null references deliveries(item_id),
 replacement uuid primary key references deliveries(item_id),
 check(original<>replacement)
);

-- Acknowledgement and filing are independent of the decision ledger.
create table if not exists notice_state (
 item_id uuid primary key references deliveries(item_id),
 seen boolean not null default false,
 archived boolean not null default false,
 resolved boolean not null default false
);
create index if not exists review_by_notice on failure_reviews(notice, created_at desc);
