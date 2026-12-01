-- =====================================================================
-- Usuario de la aplicación con permisos limitados (recomendación del taller:
-- no usar admin_eureka desde el código Java).
-- Cambie la contraseña antes de ejecutar y NO la suba al repositorio.
-- =====================================================================

CREATE USER IF NOT EXISTS 'eureka_app'@'%' IDENTIFIED BY 'CAMBIAR_ESTA_CLAVE';

GRANT SELECT, INSERT, UPDATE, DELETE
ON eurekabank_db.* TO 'eureka_app'@'%';

FLUSH PRIVILEGES;
