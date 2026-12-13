-- Initial reference data for countries and cities (with optional state/province).
-- Admins can add more rows; no code change or redeploy needed.

INSERT INTO country (id, name, iso_code) VALUES
    (gen_random_uuid(), 'India',                'IN'),
    (gen_random_uuid(), 'Hong Kong',            'HK'),
    (gen_random_uuid(), 'Singapore',            'SG'),
    (gen_random_uuid(), 'United Arab Emirates', 'AE'),
    (gen_random_uuid(), 'United Kingdom',       'GB'),
    (gen_random_uuid(), 'United States',        'US');

INSERT INTO city (id, country_id, name, state)
SELECT gen_random_uuid(), c.id, v.city_name, v.state_name
FROM (VALUES
    ('IN', 'Mumbai',     'Maharashtra'),
    ('IN', 'Pune',       'Maharashtra'),
    ('IN', 'Bengaluru',  'Karnataka'),
    ('IN', 'New Delhi',  'Delhi'),
    ('IN', 'Chennai',    'Tamil Nadu'),
    ('IN', 'Hyderabad',  'Telangana'),
    ('IN', 'Kolkata',    'West Bengal'),
    ('IN', 'Ahmedabad',  'Gujarat'),
    ('IN', 'Noida',      'Uttar Pradesh'),
    ('IN', 'Jaipur',     'Rajasthan'),
    ('IN', 'Chandigarh', 'Chandigarh'),
    ('HK', 'Hong Kong',  NULL),
    ('SG', 'Singapore',  NULL),
    ('AE', 'Dubai',      'Dubai'),
    ('GB', 'London',     'England'),
    ('US', 'New York',   'New York')
) AS v(iso_code, city_name, state_name)
JOIN country c ON c.iso_code = v.iso_code;
