create table if not exists lab_entities (
    id varchar(36) primary key,
    payload clob not null
);

create table if not exists migration_plans (
    id varchar(36) primary key,
    payload clob not null
);
