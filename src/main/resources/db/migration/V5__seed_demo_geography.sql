-- Clearly labelled demonstration geography; replace with the Secretariat's authoritative reference data.
INSERT INTO counties(id,name) VALUES (1,'Demo County');
INSERT INTO sub_counties(id,county_id,name) VALUES (1,1,'Demo Sub-county');
INSERT INTO locations(id,sub_county_id,name) VALUES (1,1,'Demo Location');
INSERT INTO sub_locations(id,location_id,name) VALUES (1,1,'Demo Sub-location');
INSERT INTO villages(id,sub_location_id,name) VALUES (1,1,'Demo Village');
