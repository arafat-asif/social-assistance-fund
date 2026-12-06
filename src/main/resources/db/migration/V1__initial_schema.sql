CREATE TABLE counties (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100) NOT NULL UNIQUE);
CREATE TABLE sub_counties (id INT AUTO_INCREMENT PRIMARY KEY, county_id INT NOT NULL, name VARCHAR(100) NOT NULL,
  CONSTRAINT fk_sub_county_county FOREIGN KEY(county_id) REFERENCES counties(id), CONSTRAINT uk_sub_county UNIQUE(county_id,name));
CREATE TABLE locations (id INT AUTO_INCREMENT PRIMARY KEY, sub_county_id INT NOT NULL, name VARCHAR(100) NOT NULL,
  CONSTRAINT fk_location_sub_county FOREIGN KEY(sub_county_id) REFERENCES sub_counties(id), CONSTRAINT uk_location UNIQUE(sub_county_id,name));
CREATE TABLE sub_locations (id INT AUTO_INCREMENT PRIMARY KEY, location_id INT NOT NULL, name VARCHAR(100) NOT NULL,
  CONSTRAINT fk_sub_location_location FOREIGN KEY(location_id) REFERENCES locations(id), CONSTRAINT uk_sub_location UNIQUE(location_id,name));
CREATE TABLE villages (id INT AUTO_INCREMENT PRIMARY KEY, sub_location_id INT NOT NULL, name VARCHAR(100) NOT NULL,
  CONSTRAINT fk_village_sub_location FOREIGN KEY(sub_location_id) REFERENCES sub_locations(id), CONSTRAINT uk_village UNIQUE(sub_location_id,name));

CREATE TABLE programmes (id INT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(30) NOT NULL UNIQUE, name VARCHAR(120) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE);
CREATE TABLE sexes (code VARCHAR(20) PRIMARY KEY, label VARCHAR(100) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE);
CREATE TABLE marital_statuses (code VARCHAR(30) PRIMARY KEY, label VARCHAR(100) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE);
CREATE TABLE application_statuses (code VARCHAR(32) PRIMARY KEY, label VARCHAR(100) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE);
INSERT INTO sexes(code,label) VALUES ('FEMALE','Female'),('MALE','Male'),('OTHER','Other');
INSERT INTO marital_statuses(code,label) VALUES ('SINGLE','Single'),('MARRIED','Married'),('DIVORCED','Divorced'),('WIDOWED','Widowed');
INSERT INTO application_statuses(code,label) VALUES
 ('DRAFT','Draft'),('SUBMITTED','Submitted'),('UNDER_REVIEW','Under review'),
 ('APPROVED','Approved'),('REJECTED','Rejected'),('RETURNED_FOR_CORRECTION','Returned for correction');
INSERT INTO programmes(code,name) VALUES
 ('OVC','Orphans and vulnerable children'),('ELDERLY','Poor elderly persons'),('DISABILITY','Persons with disability'),
 ('EXTREME_POVERTY','Persons in extreme poverty'),('OTHER','Other');

CREATE TABLE social_applications (
 id INT AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 first_name VARCHAR(80) NOT NULL, middle_name VARCHAR(80), last_name VARCHAR(80) NOT NULL,
 id_number VARCHAR(20) NOT NULL UNIQUE, application_date DATE NOT NULL, applicant_signed_date DATE, date_of_birth DATE,
 postal_address VARCHAR(255), physical_address VARCHAR(255), telephone_contacts VARCHAR(500) NOT NULL,
 sex_code VARCHAR(20), marital_status_code VARCHAR(30), village_id INT,
 status VARCHAR(32) NOT NULL DEFAULT 'DRAFT', creator_username VARCHAR(100) NOT NULL,
 officer_name VARCHAR(120), officer_designation VARCHAR(120), officer_signature_reference VARCHAR(150), officer_signed_date DATE,
 decision_reason VARCHAR(1000), created_at DATETIME(6) NOT NULL, updated_at DATETIME(6) NOT NULL,
 CONSTRAINT fk_application_village FOREIGN KEY(village_id) REFERENCES villages(id),
 CONSTRAINT fk_application_sex FOREIGN KEY(sex_code) REFERENCES sexes(code),
 CONSTRAINT fk_application_marital FOREIGN KEY(marital_status_code) REFERENCES marital_statuses(code),
 CONSTRAINT fk_application_status FOREIGN KEY(status) REFERENCES application_statuses(code),
 CONSTRAINT ck_id_number_length CHECK (CHAR_LENGTH(id_number) <= 20),
 INDEX ix_application_status_date(status,application_date), INDEX ix_application_name(last_name,first_name)
);
CREATE TABLE application_programmes (application_id INT NOT NULL, programme_id INT NOT NULL,
 PRIMARY KEY(application_id,programme_id),
 CONSTRAINT fk_app_program_application FOREIGN KEY(application_id) REFERENCES social_applications(id),
 CONSTRAINT fk_app_program_programme FOREIGN KEY(programme_id) REFERENCES programmes(id));
CREATE TABLE application_audit_events (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, application_id INT NOT NULL, event_type VARCHAR(40) NOT NULL,
 actor_username VARCHAR(100) NOT NULL, occurred_at DATETIME(6) NOT NULL,
 previous_status VARCHAR(32), new_status VARCHAR(32), reason VARCHAR(1000), details_json JSON,
 CONSTRAINT fk_audit_application FOREIGN KEY(application_id) REFERENCES social_applications(id),
 INDEX ix_audit_application_time(application_id,occurred_at)
);
CREATE TABLE notification_outbox (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, application_id INT NOT NULL, event_key VARCHAR(120) NOT NULL UNIQUE,
 channel VARCHAR(20) NOT NULL, recipient VARCHAR(255), payload JSON NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'PENDING', attempts INT NOT NULL DEFAULT 0,
 created_at DATETIME(6) NOT NULL, sent_at DATETIME(6),
 CONSTRAINT fk_notification_application FOREIGN KEY(application_id) REFERENCES social_applications(id)
);
