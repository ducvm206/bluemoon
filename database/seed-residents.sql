-- Supplement only the two demo buildings. One atomic statement, safe to repeat.
DO $seed$
DECLARE
    building_code text;
    building_uuid uuid;
    apartment_uuid uuid;
    resident_uuid uuid;
    user_uuid uuid;
    room text;
    login text;
    display_name text;
BEGIN
    FOREACH building_code IN ARRAY ARRAY['A', 'B'] LOOP
        -- Match the original sample apartments even if the address was changed.
        SELECT b.id INTO STRICT building_uuid
        FROM buildings b
        JOIN apartments a ON a.building_id = b.id
        JOIN apartment_residents ar ON ar.apartment_id = a.id
        JOIN residents r ON r.id = ar.resident_id
        JOIN users u ON u.id = r.user_id
        WHERE b.name = building_code AND a.apartment_number = building_code || '101'
          AND ar.end_date IS NULL AND u.email = 'r' || lower(building_code) || '@example.test';

        FOR n IN 102..106 LOOP
            room := building_code || n;
            login := 'r' || lower(room) || '@example.test';
            display_name := 'Cư dân ' || room;

            IF EXISTS (
                SELECT 1 FROM users u
                JOIN roles role ON role.id = u.role_id
                JOIN residents r ON r.user_id = u.id
                JOIN apartment_residents ar ON ar.resident_id = r.id
                JOIN apartments a ON a.id = ar.apartment_id
                WHERE u.email = login AND role.name = 'RESIDENT'
                  AND a.building_id = building_uuid AND a.apartment_number = room
                  AND ar.is_primary AND ar.end_date IS NULL
            ) THEN
                CONTINUE;
            END IF;
            -- Never take over an existing apartment or reset an existing password.
            IF EXISTS (SELECT 1 FROM users WHERE lower(email) = login)
                OR EXISTS (SELECT 1 FROM residents WHERE lower(email) = login)
                OR EXISTS (SELECT 1 FROM apartments WHERE building_id = building_uuid AND apartment_number = room) THEN
                RAISE EXCEPTION 'Demo data conflict for % / %. No changes applied.', room, login;
            END IF;

            INSERT INTO users(role_id,email,password_hash,full_name,status)
            VALUES ((SELECT id FROM roles WHERE name = 'RESIDENT'),login,
                    crypt('MoonTest!2026',gen_salt('bf',10)),display_name,'ACTIVE')
            RETURNING id INTO user_uuid;
            INSERT INTO residents(user_id,full_name,email)
            VALUES (user_uuid,display_name,login) RETURNING id INTO resident_uuid;
            INSERT INTO apartments(building_id,apartment_number,floor_number,area_sqm,status)
            VALUES (building_uuid,room,1,60,'OCCUPIED') RETURNING id INTO apartment_uuid;
            INSERT INTO apartment_residents(apartment_id,resident_id,relationship,is_primary,start_date)
            VALUES (apartment_uuid,resident_uuid,'OWNER',true,current_date);
        END LOOP;
    END LOOP;
END
$seed$;
