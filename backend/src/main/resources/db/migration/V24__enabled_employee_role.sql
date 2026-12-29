INSERT INTO app_user_role(user_id, role)
SELECT id, 'EMPLOYEE' FROM app_user u
WHERE NOT EXISTS (SELECT 1 FROM app_user_role r WHERE r.user_id=u.id AND r.role='EMPLOYEE');
