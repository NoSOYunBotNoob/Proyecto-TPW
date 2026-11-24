package com.eventoitch;

import com.eventoitch.config.MigracionUnicidadInscripciones;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.junit.jupiter.api.Assertions.*;

/** Usa un servidor MySQL aislado, nunca el datasource privado de la aplicacion. */
@EnabledIfSystemProperty(named="test.mysql.url", matches="jdbc:mysql:.*")
class MigracionUnicidadMySqlTest {
    private Connection conexion;
    private String esquema;
    private MigracionUnicidadInscripciones migracion;

    @BeforeEach void preparar() throws Exception {
        var ds = new DriverManagerDataSource(System.getProperty("test.mysql.url"), "root", "");
        conexion = ds.getConnection();
        esquema = "prueba_agenda_" + UUID.randomUUID().toString().replace("-", "");
        ejecutar("CREATE DATABASE " + esquema);
        ejecutar("USE " + esquema);
        ds.setUrl(System.getProperty("test.mysql.url") + esquema);
        migracion = new MigracionUnicidadInscripciones(ds);
    }
    @AfterEach void limpiar() throws Exception {
        if (conexion != null) {
            try { if (esquema != null) ejecutar("DROP DATABASE " + esquema); }
            finally { conexion.close(); }
        }
    }
    void ejecutar(String sql) throws SQLException {
        try (var s=conexion.createStatement()) { s.execute(sql); }
    }
    long cantidad() throws SQLException {
        try (var s=conexion.createStatement(); var r=s.executeQuery("SELECT COUNT(*) FROM inscripciones")) {
            r.next(); return r.getLong(1);
        }
    }
    void tabla(String indice) throws SQLException {
        ejecutar("CREATE TABLE inscripciones (id BIGINT PRIMARY KEY, evento_id BIGINT NOT NULL, "
            + "estudiante_id BIGINT NOT NULL, agenda_id BIGINT NULL, " + indice + ")");
    }
    @Test void actualizaElIndiceAntiguoConservaDatosYPermiteDosAgendas() throws Exception {
        tabla("UNIQUE KEY uk_inscripcion_evento_estudiante (evento_id,estudiante_id)");
        ejecutar("INSERT INTO inscripciones VALUES (1,10,20,30)");
        assertTrue(migracion.initializeDatabase());
        ejecutar("INSERT INTO inscripciones VALUES (2,10,20,31)");
        assertThrows(SQLException.class, () -> ejecutar("INSERT INTO inscripciones VALUES (3,10,20,30)"));
        assertEquals(2,cantidad());
        assertFalse(migracion.initializeDatabase());
    }
    @Test void reconoceIndicesAntiguosConOtroNombreYOrden() throws Exception {
        tabla("UNIQUE KEY legado (estudiante_id,evento_id)");
        assertTrue(migracion.initializeDatabase());
        ejecutar("INSERT INTO inscripciones VALUES (1,10,20,30),(2,10,20,31)");
        assertFalse(migracion.initializeDatabase());
    }
    @Test void unEsquemaActualizadoNoNecesitaAlteraciones() throws Exception {
        tabla("UNIQUE KEY otro_nombre (estudiante_id,agenda_id)");
        assertFalse(migracion.initializeDatabase());
    }
    @Test void agregaLaAgendaSinAsignarHorariosAInscripcionesHistoricas() throws Exception {
        ejecutar("CREATE TABLE inscripciones (id BIGINT PRIMARY KEY,evento_id BIGINT NOT NULL,"
            + "estudiante_id BIGINT NOT NULL,UNIQUE KEY antiguo(evento_id,estudiante_id))");
        ejecutar("INSERT INTO inscripciones VALUES(1,10,20)");
        assertTrue(migracion.initializeDatabase());
        try(var s=conexion.createStatement();var r=s.executeQuery("SELECT id,agenda_id FROM inscripciones")) {
            assertTrue(r.next());assertEquals(1,r.getLong(1));assertNull(r.getObject(2));
        }
    }
    @Test void noEliminaDatosNiElIndiceAnteriorSiHayAgendasDuplicadas() throws Exception {
        tabla("UNIQUE KEY anterior (evento_id,estudiante_id)");
        ejecutar("INSERT INTO inscripciones VALUES(1,10,20,30),(2,11,20,30)");
        assertThrows(IllegalStateException.class, migracion::initializeDatabase);
        assertEquals(2,cantidad());
        assertThrows(SQLException.class, () -> ejecutar("INSERT INTO inscripciones VALUES(3,10,20,31)"));
        ejecutar("UPDATE inscripciones SET agenda_id=32 WHERE id=2");
        assertTrue(migracion.initializeDatabase());
    }
    @Test void dosArranquesConcurrentesCompartenLaMigracion() throws Exception {
        tabla("UNIQUE KEY anterior (evento_id,estudiante_id)");
        try(var executor=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var inicio=new java.util.concurrent.CountDownLatch(1);
            var uno=executor.submit(() -> {inicio.await();return migracion.initializeDatabase();});
            var dos=executor.submit(() -> {inicio.await();return migracion.initializeDatabase();});
            inicio.countDown();
            assertNotEquals(uno.get(40,java.util.concurrent.TimeUnit.SECONDS),dos.get(40,java.util.concurrent.TimeUnit.SECONDS));
        }
        assertFalse(migracion.initializeDatabase());
    }
}
