-- Instants must not depend on the time zone of the database session.
alter table conference_session alter column created_at set data type timestamp with time zone;
alter table conference_session alter column finalized_at set data type timestamp with time zone;
