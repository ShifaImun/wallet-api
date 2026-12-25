-- Money is stored in minor units (cents) as whole numbers, never as decimals.
create table accounts (
    id            uuid primary key,
    owner_name    varchar(100) not null,
    currency      varchar(3)   not null,
    balance_minor bigint       not null default 0 check (balance_minor >= 0),
    created_at    timestamptz  not null
);

create table transfers (
    id              uuid primary key,
    idempotency_key varchar(100) not null unique,
    from_account_id uuid         not null references accounts (id),
    to_account_id   uuid         not null references accounts (id),
    amount_minor    bigint       not null check (amount_minor > 0),
    created_at      timestamptz  not null,
    check (from_account_id <> to_account_id)
);

-- One signed row per balance change, so a balance can always be explained.
create table ledger_entries (
    id           bigint generated always as identity primary key,
    account_id   uuid        not null references accounts (id),
    transfer_id  uuid        references transfers (id),
    amount_minor bigint      not null check (amount_minor <> 0),
    created_at   timestamptz not null
);

create index ledger_entries_account_idx on ledger_entries (account_id, id desc);
