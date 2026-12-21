-- Run with psql -v ON_ERROR_STOP=1 -f database/seed.sql on a NEW development cluster.
BEGIN;
CREATE EXTENSION IF NOT EXISTS pgcrypto;
INSERT INTO users(role_id,email,password_hash,full_name,status)
SELECT r.id, s.login || '@example.test', crypt('MoonTest!2026',gen_salt('bf',10)), s.full_name, 'ACTIVE'
FROM (VALUES
    ('admin','ADMIN','Quản trị viên'),
    ('ma','MANAGER','Quản lý tòa A'), ('mb','MANAGER','Quản lý tòa B'),
    ('ra','RESIDENT','Cư dân A101'), ('rb','RESIDENT','Cư dân B101')
) s(login,role_name,full_name) JOIN roles r ON r.name=s.role_name;

INSERT INTO buildings(name,address,manager_id)
SELECT upper(substr(email,2,1)), 'Hà Nội', id FROM users WHERE email IN ('ma@example.test','mb@example.test');
INSERT INTO apartments(building_id,apartment_number,floor_number,area_sqm,status)
SELECT id, name || '101', 1, 60, 'OCCUPIED' FROM buildings;
INSERT INTO residents(user_id,full_name,email)
SELECT id, full_name, email FROM users WHERE email IN ('ra@example.test','rb@example.test');
INSERT INTO apartment_residents(apartment_id,resident_id,is_primary,start_date)
SELECT a.id,r.id,true,current_date FROM apartments a JOIN residents r
ON upper(substr(r.email,2,1))=left(a.apartment_number,1);

INSERT INTO fee_categories(name,calculation_method,unit) VALUES
('Quản lý','FIXED','m²'),('Cố định','FIXED','căn'),('Điện','PER_UNIT','kWh');
INSERT INTO fee_rates(fee_category_id,unit_price,effective_from,effective_to)
SELECT id, CASE unit WHEN 'm²' THEN 5000 WHEN 'kWh' THEN 3000 ELSE 50000 END,
       date_trunc('month',current_date)::date, (date_trunc('month',current_date)+interval '12 months - 1 day')::date
FROM fee_categories;
INSERT INTO utility_readings(apartment_id,fee_category_id,billing_period,previous_reading,current_reading,recorded_by)
SELECT a.id,f.id,date_trunc('month',current_date)::date,100,150,b.manager_id
FROM apartments a JOIN buildings b ON b.id=a.building_id CROSS JOIN fee_categories f WHERE f.unit='kWh';

INSERT INTO invoices(apartment_id,billing_period,due_date,subtotal,total_amount,status,issued_at,created_by)
SELECT a.id,date_trunc('month',current_date)::date,current_date+15,500000,500000,
       CASE WHEN b.name='A' THEN 'ISSUED' ELSE 'DRAFT' END,
       CASE WHEN b.name='A' THEN now() END,b.manager_id
FROM apartments a JOIN buildings b ON b.id=a.building_id;
INSERT INTO invoice_items(invoice_id,fee_category_id,description,quantity,unit_price,amount,utility_reading_id)
SELECT i.id,f.id,f.name,q.quantity,r.unit_price,q.quantity*r.unit_price,u.id
FROM invoices i JOIN apartments a ON a.id=i.apartment_id CROSS JOIN fee_categories f
JOIN fee_rates r ON r.fee_category_id=f.id
LEFT JOIN utility_readings u ON u.apartment_id=i.apartment_id AND u.billing_period=i.billing_period AND u.fee_category_id=f.id
CROSS JOIN LATERAL (SELECT CASE f.unit WHEN 'm²' THEN a.area_sqm WHEN 'kWh' THEN u.consumption ELSE 1 END AS quantity) q;
-- Add the other homes after billing so only A101 and B101 have initial invoices.
\ir seed-residents.sql
COMMIT;
