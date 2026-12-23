ALTER TABLE tb_odsy_job_application
    DROP CONSTRAINT ck_odsy_job_application_status,
    ADD CONSTRAINT ck_odsy_job_application_status CHECK (status IN
        ('INTERESTED', 'APPLIED', 'DOCUMENT_PASSED', 'INTERVIEW', 'INTERVIEW_NO_SHOW', 'OFFER', 'REJECTED'));
