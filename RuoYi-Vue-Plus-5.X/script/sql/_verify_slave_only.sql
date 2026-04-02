SELECT COUNT(*) AS status_request_exists FROM information_schema.tables
  WHERE table_schema = DATABASE() AND table_name = 'rpm_project_status_request';
