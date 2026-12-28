-- A mistake in the code can't store a state that doesn't exist.
alter table conference_session add constraint conference_session_status
    check ((status = 'OPEN' and finalized_at is null) or (status = 'FINALIZED' and finalized_at is not null));
alter table conference_item add constraint conference_item_state check (state in ('PENDING', 'CONFIRMED', 'MISSING'));
alter table team_member add constraint team_member_role check (member_role in ('OPERATOR', 'MANAGER'));

-- The unique constraint on (session_id, package_id) already finds the items of a session.
drop index idx_conference_item_session;
