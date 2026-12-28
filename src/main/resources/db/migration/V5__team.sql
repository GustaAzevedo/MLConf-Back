-- Who can sign in. A member who leaves stays here, inactive.
create table team_member (
    id uuid primary key,
    username varchar(40) not null,
    password_hash varchar(100) not null,
    member_role varchar(20) not null,
    active boolean not null,
    created_at timestamp with time zone not null,
    constraint uq_team_member_username unique (username)
);

-- The list of checks starts with the newest.
create index idx_conference_session_created_at on conference_session (created_at);
