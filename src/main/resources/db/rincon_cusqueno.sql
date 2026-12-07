-- =====================================================================
-- Sistema de Reservas "El Rincon Cusqueno" - Esquema fisico MySQL 8.0
-- Se puede ejecutar en MySQL Workbench o lo ejecuta la aplicacion al iniciar.
-- Es idempotente: puede ejecutarse varias veces sin perder datos.
-- =====================================================================
CREATE DATABASE IF NOT EXISTS rincon_cusqueno CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE rincon_cusqueno;

CREATE TABLE IF NOT EXISTS cliente (
  id_cliente INT AUTO_INCREMENT PRIMARY KEY,
  nombres VARCHAR(80) NOT NULL,
  apellidos VARCHAR(80) NOT NULL,
  telefono VARCHAR(20) NOT NULL,
  correo VARCHAR(120) NULL,
  creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_cliente_telefono UNIQUE (telefono)
);

CREATE TABLE IF NOT EXISTS mesa (
  id_mesa INT AUTO_INCREMENT PRIMARY KEY,
  numero INT NOT NULL UNIQUE,
  capacidad INT NOT NULL,
  estado ENUM('Disponible','Mantenimiento','Inactiva') NOT NULL DEFAULT 'Disponible',
  CONSTRAINT chk_mesa_numero CHECK (numero > 0),
  CONSTRAINT chk_mesa_capacidad CHECK (capacidad > 0)
);

CREATE TABLE IF NOT EXISTS usuario (
  id_usuario INT AUTO_INCREMENT PRIMARY KEY,
  nombre_usuario VARCHAR(50) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  rol ENUM('Recepcionista','Administrador') NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS reserva (
  id_reserva INT AUTO_INCREMENT PRIMARY KEY,
  id_cliente INT NOT NULL,
  id_mesa INT NULL,
  id_usuario_crea INT NOT NULL,
  fecha DATE NOT NULL,
  hora_inicio TIME NOT NULL,
  duracion_minutos INT NOT NULL DEFAULT 120,
  hora_fin TIME GENERATED ALWAYS AS (ADDTIME(hora_inicio, SEC_TO_TIME(duracion_minutos * 60))) STORED,
  cantidad_personas INT NOT NULL,
  estado ENUM('Pendiente','Confirmada','Cancelada','Completada') NOT NULL DEFAULT 'Pendiente',
  observacion VARCHAR(250) NULL,
  fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_reserva_cliente FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente),
  CONSTRAINT fk_reserva_mesa FOREIGN KEY (id_mesa) REFERENCES mesa(id_mesa),
  CONSTRAINT fk_reserva_usuario FOREIGN KEY (id_usuario_crea) REFERENCES usuario(id_usuario),
  CONSTRAINT chk_reserva_personas CHECK (cantidad_personas > 0),
  CONSTRAINT chk_reserva_duracion CHECK (duracion_minutos BETWEEN 30 AND 240),
  CONSTRAINT chk_reserva_mismo_dia CHECK (hora_fin <= '24:00:00'),
  CONSTRAINT chk_reserva_confirmada_con_mesa CHECK (estado <> 'Confirmada' OR id_mesa IS NOT NULL),
  INDEX idx_reserva_franja (id_mesa, fecha, estado, hora_inicio)
);

-- ---------------------------------------------------------------------
-- Regla de negocio RF12 en la base de datos: una mesa no puede tener dos
-- reservas activas (Pendiente/Confirmada) cuyas franjas se crucen, ni recibir
-- mas personas que su capacidad, ni usarse si esta en mantenimiento o inactiva.
-- Se valida al INSERTAR y al ACTUALIZAR (CU04 Modificar, CU07 Asignar mesa).
-- ---------------------------------------------------------------------
DROP PROCEDURE IF EXISTS sp_validar_reserva;
DROP TRIGGER IF EXISTS trg_validar_solapamiento_insert;
DROP TRIGGER IF EXISTS trg_validar_solapamiento_update;

DELIMITER //
CREATE PROCEDURE sp_validar_reserva(
  IN p_id_reserva INT,
  IN p_id_mesa INT,
  IN p_fecha DATE,
  IN p_hora_inicio TIME,
  IN p_duracion INT,
  IN p_personas INT,
  IN p_estado VARCHAR(20))
BEGIN
  DECLARE v_hora_fin TIME;
  DECLARE v_capacidad INT;
  DECLARE v_estado_mesa VARCHAR(20);
  DECLARE v_cruces INT DEFAULT 0;

  IF p_id_mesa IS NOT NULL AND p_estado IN ('Pendiente', 'Confirmada') THEN
    SET v_hora_fin = ADDTIME(p_hora_inicio, SEC_TO_TIME(p_duracion * 60));

    SELECT capacidad, estado INTO v_capacidad, v_estado_mesa
      FROM mesa WHERE id_mesa = p_id_mesa;

    IF v_estado_mesa <> 'Disponible' THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'La mesa seleccionada está en mantenimiento o inactiva.';
    END IF;

    IF p_personas > v_capacidad THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'La cantidad de personas supera la capacidad de la mesa.';
    END IF;

    SELECT COUNT(*) INTO v_cruces FROM reserva
     WHERE id_mesa = p_id_mesa
       AND fecha = p_fecha
       AND estado IN ('Pendiente', 'Confirmada')
       AND id_reserva <> IFNULL(p_id_reserva, 0)
       AND p_hora_inicio < hora_fin
       AND v_hora_fin > hora_inicio;

    IF v_cruces > 0 THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Error RF12: Solapamiento de horario en la mesa seleccionada.';
    END IF;
  END IF;
END //

CREATE TRIGGER trg_validar_solapamiento_insert BEFORE INSERT ON reserva
FOR EACH ROW
  CALL sp_validar_reserva(NULL, NEW.id_mesa, NEW.fecha, NEW.hora_inicio,
                          NEW.duracion_minutos, NEW.cantidad_personas, NEW.estado) //

CREATE TRIGGER trg_validar_solapamiento_update BEFORE UPDATE ON reserva
FOR EACH ROW
  CALL sp_validar_reserva(NEW.id_reserva, NEW.id_mesa, NEW.fecha, NEW.hora_inicio,
                          NEW.duracion_minutos, NEW.cantidad_personas, NEW.estado) //
DELIMITER ;

-- ---------------------------------------------------------------------
-- Datos iniciales: catalogo de mesas del salon y clientes de ejemplo.
-- Los usuarios iniciales los crea la aplicacion (con contrasena cifrada BCrypt).
-- ---------------------------------------------------------------------
INSERT IGNORE INTO mesa (numero, capacidad, estado) VALUES
  (1, 2, 'Disponible'),
  (2, 4, 'Disponible'),
  (3, 4, 'Disponible'),
  (4, 4, 'Disponible'),
  (5, 6, 'Disponible'),
  (6, 4, 'Mantenimiento'),
  (7, 8, 'Disponible'),
  (8, 2, 'Disponible');

INSERT IGNORE INTO cliente (nombres, apellidos, telefono, correo) VALUES
  ('Carlos', 'Quispe Mendoza', '984112390', 'carlos.quispe@correo.pe'),
  ('María', 'Huamán Torres', '987654321', NULL),
  ('Rosa', 'Condori Apaza', '956321478', 'rosa.condori@correo.pe');
