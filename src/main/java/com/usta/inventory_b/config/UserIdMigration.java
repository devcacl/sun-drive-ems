package com.usta.inventory_b.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class UserIdMigration {

    @Bean
    @Order(0)
    ApplicationRunner migrateUserIds(DataSource dataSource) {
        return arguments -> {
            try (Connection connection = dataSource.getConnection()) {
                if (!isTextColumn(connection, "usuarios", "cedula")) {
                    return;
                }

                if (hasNonNumericIds(connection, "usuarios") || hasNonNumericIds(connection, "ventas")) {
                    throw new IllegalStateException("User IDs cannot be converted to automatic numeric IDs because "
                            + "there are non-numeric values in cedula.");
                }

                try (Statement statement = connection.createStatement()) {
                    for (String foreignKey : userForeignKeys(connection)) {
                        statement.execute("ALTER TABLE ventas DROP CONSTRAINT \"" + foreignKey + "\"");
                    }
                    statement.execute("ALTER TABLE ventas ALTER COLUMN cedula TYPE BIGINT USING cedula::BIGINT");
                    statement.execute("ALTER TABLE usuarios ALTER COLUMN cedula TYPE BIGINT USING cedula::BIGINT");
                    statement.execute("ALTER TABLE ventas ADD CONSTRAINT fk_ventas_usuario_cedula "
                            + "FOREIGN KEY (cedula) REFERENCES usuarios(cedula)");
                }
                configureSequence(connection);
            }
        };
    }

    private boolean isTextColumn(Connection connection, String table, String column) throws SQLException {
        String sql = "SELECT data_type FROM information_schema.columns "
                + "WHERE table_schema = current_schema() AND table_name = '" + table + "' "
                + "AND column_name = '" + column + "'";
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            return result.next() && result.getString("data_type").contains("character");
        }
    }

    private boolean hasNonNumericIds(Connection connection, String table) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM " + table
                + " WHERE cedula IS NOT NULL AND cedula !~ '^[0-9]+$')";
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            return result.next() && result.getBoolean(1);
        }
    }

    private List<String> userForeignKeys(Connection connection) throws SQLException {
        String sql = "SELECT conname FROM pg_constraint "
                + "WHERE contype = 'f' AND conrelid = 'ventas'::regclass "
                + "AND confrelid = 'usuarios'::regclass";
        List<String> foreignKeys = new ArrayList<>();
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                foreignKeys.add(result.getString(1));
            }
        }
        return foreignKeys;
    }

    private void configureSequence(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE SEQUENCE IF NOT EXISTS usuarios_cedula_seq");
            statement.execute("ALTER SEQUENCE usuarios_cedula_seq OWNED BY usuarios.cedula");
            statement.execute("ALTER TABLE usuarios ALTER COLUMN cedula SET DEFAULT nextval('usuarios_cedula_seq')");
            statement.execute("SELECT setval('usuarios_cedula_seq', "
                    + "COALESCE((SELECT MAX(cedula) FROM usuarios), 0) + 1, false)");
        }
    }
}
