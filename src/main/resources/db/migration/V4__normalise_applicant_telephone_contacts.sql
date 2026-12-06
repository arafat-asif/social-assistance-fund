CREATE TABLE application_telephone_contacts (
  application_id INT NOT NULL,
  contact_order INT NOT NULL,
  telephone_number VARCHAR(30) NOT NULL,
  PRIMARY KEY (application_id, contact_order),
  CONSTRAINT fk_telephone_contact_application FOREIGN KEY (application_id)
    REFERENCES social_applications(id) ON DELETE CASCADE,
  CONSTRAINT uk_application_telephone_number UNIQUE (application_id, telephone_number)
);

ALTER TABLE social_applications DROP COLUMN telephone_contacts;
