CREATE TABLE workflow_idempotency_keys (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  idempotency_key VARCHAR(100) NOT NULL,
  application_id INT NOT NULL,
  action_name VARCHAR(30) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uk_workflow_idempotency_key UNIQUE (idempotency_key),
  CONSTRAINT fk_workflow_idempotency_application FOREIGN KEY (application_id) REFERENCES social_applications(id),
  INDEX ix_workflow_idempotency_application (application_id, action_name)
);

ALTER TABLE social_applications
  ADD CONSTRAINT ck_applicant_signed_date CHECK (applicant_signed_date IS NULL OR applicant_signed_date >= application_date);
