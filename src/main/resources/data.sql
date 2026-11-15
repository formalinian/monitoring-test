insert into client (id, full_name, epk_id, card_status)
values ('00000000-0000-4000-8000-000000000001', 'Demo Client', 'DEMO-CLIENT', 'ACTIVE');

insert into loan_agreement (id, client_id, agreement_number, card_status)
values ('00000000-0000-4000-8000-000000000011', '00000000-0000-4000-8000-000000000001', 'DEMO-01', 'ACTIVE'),
       ('00000000-0000-4000-8000-000000000012', '00000000-0000-4000-8000-000000000001', 'DEMO-02', 'ACTIVE');

insert into additional_condition (id, loan_agreement_id, condition_short_name, card_status)
values ('00000000-0000-4000-8000-000000000021', '00000000-0000-4000-8000-000000000011', 'Demo condition', 'ACTIVE');
