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
