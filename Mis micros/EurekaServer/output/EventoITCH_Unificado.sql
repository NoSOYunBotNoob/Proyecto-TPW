-- Archivo original eiagenda.sql
-- MySQL dump 10.13  Distrib 26.7.0, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: eiagenda
-- ------------------------------------------------------
-- Server version	26.7.0

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `eiagenda`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `eiagenda` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `eiagenda`;

--
-- Table structure for table `agenda`
--

DROP TABLE IF EXISTS `agenda`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `agenda` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `eliminado` bit(1) NOT NULL,
  `espacio_id` bigint NOT NULL,
  `estado_disponibilidad` enum('BLOQUEADO','CANCELADO','RESERVADO') NOT NULL,
  `evento_id` bigint NOT NULL,
  `fecha` date NOT NULL,
  `fecha_eliminacion` datetime(6) DEFAULT NULL,
  `hora_fin` time NOT NULL,
  `hora_inicio` time NOT NULL,
  `fecha_fin` date DEFAULT NULL,
  `fecha_inicio` date DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_agenda_evento` (`evento_id`),
  KEY `idx_agenda_espacio_fecha` (`espacio_id`,`fecha`),
  KEY `idx_agenda_horario` (`espacio_id`,`fecha`,`hora_inicio`,`hora_fin`),
  KEY `idx_agenda_estado` (`estado_disponibilidad`),
  KEY `idx_agenda_eliminado` (`eliminado`),
  KEY `idx_agenda_rango` (`espacio_id`,`fecha_inicio`,`fecha_fin`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `agenda_qr_pendientes`
--

DROP TABLE IF EXISTS `agenda_qr_pendientes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `agenda_qr_pendientes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `completada` bit(1) NOT NULL,
  `eventoId` bigint NOT NULL,
  `intentos` int NOT NULL,
  `ultimoError` varchar(200) DEFAULT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `agenda_sesiones`
--

DROP TABLE IF EXISTS `agenda_sesiones`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `agenda_sesiones` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `agenda_id` bigint NOT NULL,
  `eliminado` bit(1) NOT NULL,
  `espacio_id` bigint NOT NULL,
  `estado_disponibilidad` enum('BLOQUEADO','CANCELADO','RESERVADO') NOT NULL,
  `evento_id` bigint NOT NULL,
  `fecha` date NOT NULL,
  `fecha_original` date NOT NULL,
  `hora_fin` time NOT NULL,
  `hora_inicio` time NOT NULL,
  `modificada` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agenda_dia_original` (`agenda_id`,`fecha_original`),
  KEY `idx_sesion_ocupacion` (`espacio_id`,`fecha`,`hora_inicio`,`hora_fin`)
) ENGINE=InnoDB AUTO_INCREMENT=87 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-07 12:06:59


-- Archivo original eiinscripciones.sql
-- MySQL dump 10.13  Distrib 26.7.0, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: eiinscripciones
-- ------------------------------------------------------
-- Server version	26.7.0

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `eiinscripciones`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `eiinscripciones` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `eiinscripciones`;

--
-- Table structure for table `inscripcion_cupos_evento`
--

DROP TABLE IF EXISTS `inscripcion_cupos_evento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inscripcion_cupos_evento` (
  `evento_id` bigint NOT NULL,
  `capacidad` int DEFAULT NULL,
  PRIMARY KEY (`evento_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `inscripciones`
--

DROP TABLE IF EXISTS `inscripciones`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inscripciones` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `eliminado` bit(1) NOT NULL,
  `estado` enum('CANCELADO','EN_LISTA_ESPERA','INSCRITO') NOT NULL,
  `estudiante_id` bigint NOT NULL,
  `evento_id` bigint NOT NULL,
  `fecha_eliminacion` datetime(6) DEFAULT NULL,
  `fecha_inscripcion` datetime(6) NOT NULL,
  `fecha_entrada_espera` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inscripcion_evento_estudiante` (`evento_id`,`estudiante_id`),
  KEY `idx_inscripcion_evento` (`evento_id`),
  KEY `idx_inscripcion_estudiante` (`estudiante_id`),
  KEY `idx_inscripcion_estado` (`estado`),
  KEY `idx_inscripcion_eliminado` (`eliminado`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-07 12:06:59


-- Archivo original eiqr.sql
-- MySQL dump 10.13  Distrib 26.7.0, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: eiqr
-- ------------------------------------------------------
-- Server version	26.7.0

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `eiqr`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `eiqr` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `eiqr`;

--
-- Table structure for table `codigos_qr`
--

DROP TABLE IF EXISTS `codigos_qr`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `codigos_qr` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `codigo_hash` varchar(255) NOT NULL,
  `eliminado` bit(1) NOT NULL,
  `fecha_eliminacion` datetime(6) DEFAULT NULL,
  `fecha_expiracion` datetime(6) DEFAULT NULL,
  `fecha_generacion` datetime(6) NOT NULL,
  `fue_usado` bit(1) NOT NULL,
  `inscripcion_id` bigint NOT NULL,
  `qr_imagen_base64_url` longtext,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_qr_inscripcion` (`inscripcion_id`),
  UNIQUE KEY `uk_qr_codigo_hash` (`codigo_hash`),
  KEY `idx_qr_expiracion` (`fecha_expiracion`),
  KEY `idx_qr_usado` (`fue_usado`),
  KEY `idx_qr_eliminado` (`eliminado`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `codigos_qr_evento`
--

DROP TABLE IF EXISTS `codigos_qr_evento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `codigos_qr_evento` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `codigo_hash` varchar(255) NOT NULL,
  `eliminado` bit(1) NOT NULL,
  `evento_id` bigint NOT NULL,
  `fecha_eliminacion` datetime(6) DEFAULT NULL,
  `fecha_evento` date NOT NULL,
  `fecha_expiracion` datetime(6) NOT NULL,
  `fecha_generacion` datetime(6) NOT NULL,
  `qr_imagen_base64_url` longtext,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_qr_evento_dia` (`evento_id`,`fecha_evento`),
  UNIQUE KEY `uk_qr_evento_hash` (`codigo_hash`)
) ENGINE=InnoDB AUTO_INCREMENT=54 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-07 12:07:00


-- Archivo original EventoITCH_Categorias.sql
-- ============================================================
-- EVENTOITCH - MICROSERVICIO DE CATEGORIAS
-- Archivo SQL organizado a partir del dump real de MySQL 8.0
-- Base de datos: eventoitch_categorias
-- Incluye estructura y los 3 registros exportados
-- ============================================================

-- 1. CREACION DE LA BASE DE DATOS
CREATE DATABASE IF NOT EXISTS `eventoitch_categorias`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE `eventoitch_categorias`;

-- ============================================================
-- 2. TABLA: CATEGORIA
-- Almacena las categorias de los eventos institucionales.
-- estatus: 1 = activo, 0 = inactivo (eliminacion logica).
-- ATENCION: DROP TABLE borra los datos existentes al importar.
-- ============================================================
DROP TABLE IF EXISTS `categoria`;

CREATE TABLE `categoria` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `colorIdentificador` VARCHAR(255) NOT NULL,
    `descripcion` VARCHAR(255) NOT NULL,
    `estatus` BIT(1) NOT NULL,
    `nombre` VARCHAR(255) NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 3. REGISTROS EXPORTADOS
-- Se conservan exactamente los datos del dump original.
-- Nota: 'Administrativo' tiene una descripcion de eventos
-- deportivos en los datos originales; revisar si se desea.
-- ============================================================
INSERT INTO `categoria`
    (`id`, `colorIdentificador`, `descripcion`, `estatus`, `nombre`)
VALUES
    (1, '#0D6EFD', 'Eventos académicos del instituto', b'0', 'Académico'),
    (2, '#0D6EFD', 'Eventos deportivos del instituto', b'1', 'Deportivo'),
    (3, '#0D6EFD', 'Eventos deportivos del instituto', b'1', 'Administrativo');

-- ============================================================
-- 4. CONSULTAS DE VERIFICACION (OPCIONALES)
-- ============================================================
SHOW TABLES;
SELECT `id`, `nombre`, `descripcion`, `colorIdentificador`,
       `estatus` + 0 AS `estatus`
FROM `categoria`
ORDER BY `id`;


-- Archivo original EventoITCH_Espacios.sql
-- ===============================================================
-- EVENTOITCH | MICROSERVICIO DE ESPACIOS
-- Base de datos: eventoitch_espacios
-- Script organizado a partir del respaldo MySQL 8.0.44
-- Incluye estructura y datos registrados en el archivo fuente.
-- ATENCION: DROP TABLE elimina las tablas indicadas si existen.
-- Ejecutar solamente en una BD destinada a restauracion o pruebas.
-- ===============================================================

CREATE DATABASE IF NOT EXISTS `eventoitch_espacios`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `eventoitch_espacios`;

-- ===============================================================
-- 1. TABLA DE TIPOS DE ESPACIO (CATALOGO)
-- ===============================================================

DROP TABLE IF EXISTS `espacios`;
DROP TABLE IF EXISTS `tipo_espacio`;

CREATE TABLE `tipo_espacio` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `estatus` bit(1) NOT NULL DEFAULT b'1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `nombre` (`nombre`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ===============================================================
-- 2. TABLA DE ESPACIOS Y CLAVE FORANEA A TIPO_ESPACIO
-- ===============================================================

CREATE TABLE `espacios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `capacidad` int NOT NULL,
  `esAlAireLibre` bit(1) NOT NULL,
  `estado` enum('DISPONIBLE','MANTENIMIENTO','NO_DISPONIBLE') NOT NULL,
  `estatus` bit(1) NOT NULL,
  `fotoLugar` varchar(255) DEFAULT NULL,
  `nombre` varchar(255) NOT NULL,
  `ubicacionFisica` varchar(255) NOT NULL,
  `tipo_espacio_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_espacio_tipo` (`tipo_espacio_id`),
  CONSTRAINT `fk_espacio_tipo` FOREIGN KEY (`tipo_espacio_id`) REFERENCES `tipo_espacio` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ===============================================================
-- 3. REGISTROS DE TIPOS DE ESPACIO
-- ===============================================================

INSERT INTO `tipo_espacio` (`id`, `nombre`, `descripcion`, `estatus`) VALUES
(1,'AULA','Salón de clases',b'1'),
(2,'AUDITORIO','Auditorio para eventos',b'1'),
(3,'CANCHA','Espacio deportivo',b'1'),
(4,'LABORATORIO','Laboratorio académico',b'1'),
(5,'SALA_AUDIOVISUAL','Sala para proyecciones y eventos audiovisuales',b'1'),
(6,'SALA_CONFERENCIAS','Espacio para conferencias y reuniones académicas',b'1');

-- ===============================================================
-- 4. REGISTROS DE ESPACIOS
-- fotoLugar es NULL en los registros del respaldo.
-- ===============================================================

INSERT INTO `espacios` (`id`, `capacidad`, `esAlAireLibre`, `estado`, `estatus`, `fotoLugar`, `nombre`, `ubicacionFisica`, `tipo_espacio_id`) VALUES
(1,250,b'0','DISPONIBLE',b'1',NULL,'Auditorio Principal','Edificio Administrativo',2),
(2,35,b'0','DISPONIBLE',b'1',NULL,'Laboratorio de Cómputo 1','Edificio de Sistemas Computacionales',4),
(3,35,b'0','DISPONIBLE',b'1',NULL,'Laboratorio de Cómputo R2','Edificio de Sistemas Computacionales',4),
(4,80,b'0','MANTENIMIENTO',b'1',NULL,'Sala Audiovisual','Edificio Académico',5),
(5,35,b'0','DISPONIBLE',b'1',NULL,'Laboratorio de Cómputo','Edificio de Sistemas Computacionales',4),
(6,75,b'0','DISPONIBLE',b'1',NULL,'Sala de Conferencias Edificio M','Edificio de Posgrado',6);

-- ===============================================================
-- 5. CONSULTAS DE VERIFICACION
-- ===============================================================

SHOW TABLES;
SELECT * FROM `tipo_espacio`;
SELECT * FROM `espacios`;
SELECT e.id, e.nombre, t.nombre AS tipo, e.capacidad, e.estado
FROM `espacios` AS e
INNER JOIN `tipo_espacio` AS t ON t.id = e.tipo_espacio_id;

-- Nota: El dump original tambien contenia `espacios_respaldo`
-- (tabla historica de migracion) y `evento` (tabla ajena a
-- este microservicio). No se incluyen en este script limpio.


-- Archivo original EventoITCH_Eventos.sql
-- ===============================================================
-- EVENTOITCH | MICROSERVICIO DE EVENTOS
-- Base de datos: eventoitch_eventos
-- Script organizado a partir del respaldo MySQL 8.0.44
-- Incluye estructura y datos registrados en el archivo fuente.
-- ATENCION: DROP TABLE elimina las tablas indicadas si existen.
-- Ejecutar solamente en una BD destinada a restauracion o pruebas.
-- ===============================================================

CREATE DATABASE IF NOT EXISTS `eventoitch_eventos`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `eventoitch_eventos`;

-- AVISO DE PROCEDENCIA:
-- El archivo recibido `eventoitch_eventos.sql` no contiene tablas.
-- La definicion y los tres registros de `evento` incluidos aqui
-- fueron recuperados del dump `eventoitch_espacios.sql`, donde
-- aparecian por separado. Verificar la BD real antes de entregar.

-- ===============================================================
-- 1. TABLA DE EVENTOS
-- categoriaId y espacioId son referencias entre microservicios,
-- no claves foraneas en esta base de datos.
-- ===============================================================

DROP TABLE IF EXISTS `evento`;

CREATE TABLE `evento` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `categoriaId` bigint NOT NULL,
  `cupoMaximo` int NOT NULL,
  `descripcion` varchar(1000) NOT NULL,
  `esAlAireLibre` bit(1) NOT NULL,
  `espacioId` bigint NOT NULL,
  `estado` enum('CAMBIO_UBICACION','CANCELADO','EN_RIESGO','FINALIZADO','MANTENIDO','PROGRAMADO','REPROGRAMADO') NOT NULL,
  `estatus` bit(1) NOT NULL,
  `organizadorId` bigint NOT NULL,
  `titulo` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ===============================================================
-- 2. REGISTROS DE EVENTOS (PROCEDENTES DEL DUMP DE ESPACIOS)
-- ===============================================================

INSERT INTO `evento` (`id`, `categoriaId`, `cupoMaximo`, `descripcion`, `esAlAireLibre`, `espacioId`, `estado`, `estatus`, `organizadorId`, `titulo`) VALUES
(1,1,180,'Conferencias',b'0',1,'REPROGRAMADO',b'1',1,'Conferencia ia y más'),
(2,1,30,'Exposición de proyectos',b'0',2,'PROGRAMADO',b'1',2,'Feria de Innovación'),
(4,3,30,'Exposición de proyectos',b'0',5,'PROGRAMADO',b'1',2,'Feria de Sistemas');

-- ===============================================================
-- 3. CONSULTAS DE VERIFICACION
-- ===============================================================

SHOW TABLES;
SELECT * FROM `evento`;
SELECT id, titulo, categoriaId, espacioId, cupoMaximo, estado
FROM `evento`;

-- Importante: Esto NO prueba que los registros esten presentes
-- actualmente en la BD eventoitch_eventos; verifica su conexion.


-- Archivo original bd_clima.sql

-- ==========================================
-- BASE DE DATOS: MICROSERVICIO DE CLIMA
-- ==========================================

CREATE DATABASE IF NOT EXISTS eventoitc_clima
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE eventoitc_clima;

DROP TABLE IF EXISTS consultas_clima;
DROP TABLE IF EXISTS condiciones_climaticas;

CREATE TABLE condiciones_climaticas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_externo VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255)
);

CREATE TABLE consultas_clima (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    evento_id BIGINT NOT NULL,
    ciudad VARCHAR(150) NOT NULL,
    latitud DECIMAL(10,7) NOT NULL,
    longitud DECIMAL(10,7) NOT NULL,
    temperatura DECIMAL(6,2),
    probabilidad_lluvia DECIMAL(5,2),
    velocidad_viento DECIMAL(6,2),
    condicion_climatica_id BIGINT NOT NULL,
    fecha_consulta DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    alerta_riesgo BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_consulta_condicion
    FOREIGN KEY (condicion_climatica_id)
    REFERENCES condiciones_climaticas(id)
);

-- Catálogo de condiciones climáticas
INSERT INTO condiciones_climaticas
(codigo_externo, nombre, descripcion)
VALUES
('0', 'Despejado', 'Cielo despejado'),
('1', 'Principalmente despejado', 'Cielo mayormente despejado'),
('2', 'Parcialmente nublado', 'Cielo parcialmente nublado'),
('3', 'Nublado', 'Cielo cubierto'),
('45', 'Niebla', 'Presencia de niebla'),
('48', 'Niebla con escarcha', 'Niebla con depósitos de escarcha'),
('51', 'Llovizna ligera', 'Llovizna de intensidad ligera'),
('53', 'Llovizna moderada', 'Llovizna de intensidad moderada'),
('55', 'Llovizna intensa', 'Llovizna de intensidad fuerte'),
('61', 'Lluvia ligera', 'Lluvia de intensidad ligera'),
('63', 'Lluvia moderada', 'Lluvia de intensidad moderada'),
('65', 'Lluvia intensa', 'Lluvia de intensidad fuerte'),
('71', 'Nieve ligera', 'Nevada ligera'),
('73', 'Nieve moderada', 'Nevada moderada'),
('75', 'Nieve intensa', 'Nevada fuerte'),
('80', 'Chubascos ligeros', 'Chubascos de lluvia ligeros'),
('81', 'Chubascos moderados', 'Chubascos moderados'),
('82', 'Chubascos violentos', 'Chubascos de gran intensidad'),
('95', 'Tormenta eléctrica', 'Tormenta con actividad eléctrica'),
('96', 'Tormenta con granizo ligero', 'Tormenta con granizo ligero'),
('99', 'Tormenta con granizo fuerte', 'Tormenta con granizo fuerte');

-- ==========================================
-- BASE DE DATOS: MICROSERVICIO DE NOTIFICACIONES
-- ==========================================

CREATE DATABASE IF NOT EXISTS eventoitc_notificaciones
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE eventoitc_notificaciones;

DROP TABLE IF EXISTS notificaciones;
DROP TABLE IF EXISTS tipos_notificacion;

CREATE TABLE tipos_notificacion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion VARCHAR(255)
);

CREATE TABLE notificaciones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    mensaje TEXT NOT NULL,
    tipo_notificacion_id BIGINT NOT NULL,
    fecha_envio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    leido BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_notificacion_tipo
    FOREIGN KEY (tipo_notificacion_id)
    REFERENCES tipos_notificacion(id)
);

-- Catálogo de tipos de notificación
INSERT INTO tipos_notificacion (nombre, descripcion)
VALUES
('GENERAL', 'Notificación general'),
('EVENTO', 'Información relacionada con eventos'),
('CLIMA', 'Alertas y actualizaciones climáticas'),
('RECORDATORIO', 'Recordatorios de actividades'),
('URGENTE', 'Notificaciones de carácter urgente');

-- ==========================================
-- VERIFICAR TABLAS Y REGISTROS
-- ==========================================

USE eventoitc_clima;
SHOW TABLES;
SELECT * FROM condiciones_climaticas;

USE eventoitc_notificaciones;
SHOW TABLES;
SELECT * FROM tipos_notificacion;

USE eventoitc_clima;

SELECT * FROM condiciones_climaticas;

SELECT * FROM consultas_clima;
