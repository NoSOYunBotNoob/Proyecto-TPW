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
