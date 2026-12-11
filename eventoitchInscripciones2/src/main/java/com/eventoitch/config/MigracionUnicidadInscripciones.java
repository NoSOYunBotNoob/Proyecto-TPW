package com.eventoitch.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.jdbc.init.DataSourceScriptDatabaseInitializer;
import org.springframework.boot.sql.init.DatabaseInitializationSettings;
import org.springframework.stereotype.Component;

/** Spring ejecuta este inicializador antes de que Hibernate valide el esquema. */
@Component
public class MigracionUnicidadInscripciones extends DataSourceScriptDatabaseInitializer {
    private static final Logger log = LoggerFactory.getLogger(MigracionUnicidadInscripciones.class);
    private static final Set<String> POR_EVENTO = Set.of("evento_id", "estudiante_id");
    private static final Set<String> POR_AGENDA = Set.of("agenda_id", "estudiante_id");

    public MigracionUnicidadInscripciones(DataSource dataSource) {
        super(dataSource, new DatabaseInitializationSettings());
    }

    @Override
    public boolean initializeDatabase() {
        try (var conexion = getDataSource().getConnection()) {
            // H2 crea el esquema nuevo mediante Hibernate en las pruebas.
            if ("H2".equals(conexion.getMetaData().getDatabaseProductName())) return false;
            String producto = conexion.getMetaData().getDatabaseProductName();
            if (!"MySQL".equals(producto) && !"MariaDB".equals(producto))
                throw new IllegalStateException("La migracion de Inscripciones requiere MySQL o MariaDB");
            String esquema;
            try (var consulta = conexion.createStatement(); var fila = consulta.executeQuery("SELECT DATABASE()")) {
                fila.next();
                esquema = fila.getString(1);
            }
            if (esquema == null) throw new IllegalStateException("DB_URL debe indicar el esquema de Inscripciones");
            String cerrojo = "eventoitch.inscripciones.agenda." + Integer.toUnsignedString(esquema.hashCode(), 16);
            try (var consulta = conexion.prepareStatement("SELECT GET_LOCK(?, 30)")) {
                consulta.setString(1, cerrojo);
                try (var fila = consulta.executeQuery()) {
                    if (!fila.next() || fila.getInt(1) != 1)
                        throw new SQLException("No se pudo adquirir el cerrojo de migracion de Inscripciones");
                }
            }
            try {
                return migrar(conexion);
            } finally {
                try (var consulta = conexion.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                    consulta.setString(1, cerrojo);
                    consulta.execute();
                } catch (SQLException ex) {
                    log.warn("No se pudo liberar explicitamente el cerrojo de migracion", ex);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo actualizar la unicidad de Inscripciones por agenda. "
                + "Revise conectividad, permisos ALTER y duplicados de agenda/estudiante. No se borraron inscripciones.", ex);
        }
    }

    private boolean migrar(Connection conexion) throws SQLException {
        var columnas = new HashSet<String>();
        try (var consulta = conexion.createStatement(); var filas = consulta.executeQuery("""
            SELECT COLUMN_NAME FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='inscripciones'
            """)) {
            while (filas.next()) columnas.add(filas.getString(1).toLowerCase(Locale.ROOT));
        }
        // Una base sin tablas sigue su provision habitual; Hibernate informara lo que falta.
        if (columnas.isEmpty()) return false;
        if (!columnas.containsAll(POR_EVENTO))
            throw new SQLException("La tabla inscripciones no tiene las columnas evento_id y estudiante_id");
        var indices = new LinkedHashMap<String, List<String>>();
        try (var consulta = conexion.createStatement(); var filas = consulta.executeQuery("""
            SELECT INDEX_NAME,COLUMN_NAME FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='inscripciones' AND NON_UNIQUE=0
            ORDER BY INDEX_NAME,SEQ_IN_INDEX
            """)) {
            while (filas.next()) indices.computeIfAbsent(filas.getString(1), n -> new ArrayList<>())
                .add(filas.getString(2).toLowerCase(Locale.ROOT));
        }
        var cambios = new ArrayList<String>();
        if (!columnas.contains("espera_manual")) cambios.add("ADD COLUMN espera_manual BOOLEAN NOT NULL DEFAULT FALSE");
        if (!columnas.contains("agenda_id")) cambios.add("ADD COLUMN agenda_id BIGINT NULL");
        if (indices.values().stream().noneMatch(c -> mismaPareja(c, POR_AGENDA)))
            cambios.add("ADD CONSTRAINT uk_inscripcion_agenda_estudiante UNIQUE (agenda_id,estudiante_id)");
        indices.forEach((nombre, columnasIndice) -> {
            if (mismaPareja(columnasIndice, POR_EVENTO))
                cambios.add("DROP INDEX `" + nombre.replace("`", "``") + "`");
        });
        if (cambios.isEmpty()) return false;
        // Un solo ALTER: si hay duplicados o faltan permisos, MySQL conserva el indice anterior.
        try (var sentencia = conexion.createStatement()) {
            sentencia.execute("ALTER TABLE inscripciones " + String.join(", ", cambios));
        }
        log.info("Esquema de Inscripciones actualizado: unicidad por agenda y estudiante");
        return true;
    }

    private static boolean mismaPareja(List<String> columnas, Set<String> pareja) {
        return columnas.size() == 2 && new HashSet<>(columnas).equals(pareja);
    }
}
