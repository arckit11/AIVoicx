import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class TestDatabase {
    public static void main(String[] args) {
        try {
            Class.forName("org.postgresql.Driver");
            String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
            try (Connection conn = DriverManager.getConnection(url, "voixuser", "voixpass123");
                 Statement stmt = conn.createStatement()) {
                
                System.out.println("✓ Connected to database");
                
                // Check for flyway_schema_history
                ResultSet rs = stmt.executeQuery(
                    "SELECT EXISTS(SELECT 1 FROM information_schema.tables WHERE table_name='flyway_schema_history')"
                );
                rs.next();
                if (rs.getBoolean(1)) {
                    System.out.println("\n✓ Flyway schema history table EXISTS");
                    ResultSet history = stmt.executeQuery(
                        "SELECT version, description, type, success FROM flyway_schema_history ORDER BY installed_rank"
                    );
                    System.out.println("\nMigrations:");
                    while (history.next()) {
                        System.out.printf("  V%d | %s | %s | Success: %s%n", 
                            history.getInt(1), history.getString(2), history.getString(3), history.getBoolean(4));
                    }
                } else {
                    System.out.println("\n✗ Flyway schema history table DOES NOT EXIST");
                }
                
                // List all tables in public schema
                System.out.println("\nTables in public schema:");
                rs = stmt.executeQuery(
                    "SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename"
                );
                while (rs.next()) {
                    System.out.println("  - " + rs.getString(1));
                }
                
                // List custom schemas
                System.out.println("\nCustom schemas:");
                rs = stmt.executeQuery(
                    "SELECT schemaname FROM information_schema.schemata WHERE schemaname NOT IN ('pg_catalog', 'information_schema', 'public') ORDER BY schemaname"
                );
                if (!rs.next()) {
                    System.out.println("  (none)");
                } else {
                    do {
                        System.out.println("  - " + rs.getString(1));
                    } while (rs.next());
                }
            }
        } catch (Exception e) {
            System.err.println("✗ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
