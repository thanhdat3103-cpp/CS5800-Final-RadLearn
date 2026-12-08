create table if not exists sessions (
    id uuid primary key,
    created_at timestamp with time zone default current_timestamp not null,
    payload clob not null
);
