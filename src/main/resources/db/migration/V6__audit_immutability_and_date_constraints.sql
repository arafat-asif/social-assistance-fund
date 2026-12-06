ALTER TABLE social_applications
  ADD CONSTRAINT ck_officer_signed_date CHECK (
    officer_signed_date IS NULL OR
    (officer_signed_date >= application_date AND officer_signed_date >= applicant_signed_date)
  );

-- The composite primary key begins with application_id; this reverse index supports programme filtering.
ALTER TABLE application_programmes
  ADD INDEX ix_application_programme_programme_id (programme_id, application_id);

CREATE TRIGGER trg_application_audit_no_update
BEFORE UPDATE ON application_audit_events
FOR EACH ROW
SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Application audit events are immutable';

CREATE TRIGGER trg_application_audit_no_delete
BEFORE DELETE ON application_audit_events
FOR EACH ROW
SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Application audit events are immutable';
