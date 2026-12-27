-- Scanned packages that are not on the expected list.
create table conference_extra_scan (
    id bigserial primary key,
    session_id uuid not null,
    package_id varchar(80) not null,
    constraint fk_conference_extra_scan_session foreign key (session_id) references conference_session(id),
    constraint uq_conference_extra_scan_session_package unique (session_id, package_id)
);
