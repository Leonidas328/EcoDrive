# EcoDrive — Cloud Leaderboard Setup (Supabase)

EcoDrive ships offline-first via `LocalLeaderboardRepository`. To enable live multiplayer sync with `CloudLeaderboardRepository`:

## 1. Create Supabase Tables
```sql
create table if not exists public.leaderboard (
  driver_id text primary key,
  callsign text not null,
  car_name text not null default 'Daily Commuter',
  best_score integer not null default 0,
  smoothness_pct integer not null default 0,
  braking_pct integer not null default 0,
  consistency_pct integer not null default 0,
  is_friend boolean not null default false,
  is_ghost boolean not null default true,
  updated_at timestamptz not null default now()
);

create table if not exists public.trips (
  trip_id text primary key,
  callsign text not null,
  car_name text not null,
  score integer not null,
  distance_km real not null,
  duration_sec integer not null,
  smoothness_pct integer not null,
  braking_pct integer not null,
  consistency_pct integer not null,
  created_at timestamptz not null default now()
);
```

## 2. Enable Row Level Security (RLS)
```sql
alter table public.leaderboard enable row level security;
alter table public.trips enable row level security;

create policy "Public read leaderboard" on public.leaderboard for select using (true);
create policy "Insert trip scores" on public.trips for insert with check (score >= 0 and score <= 100000);
```

## 3. Wire `CloudConfig`
Pass your project URL and anon key into `CloudLeaderboardRepository(localRepo, CloudConfig(url, anonKey))` inside `EcoDriveApplication.kt`. Never commit live keys to git — inject via `local.properties` / `BuildConfig` or CI secrets.
