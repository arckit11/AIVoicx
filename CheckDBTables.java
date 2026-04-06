import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class CheckDBTables {
    public static void main(String[] args) throws Exception {
        Class.forName("org.postgresql.Driver");
        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        String user = "voixuser";
        String password = "voixpass123";
        
        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {
            
            // Check all schemas
            System.out.println("=== DATABASE SCHEMAS ===");
            ResultSet schemasRs = stmt.executeQuery(
                "SELECT schemaname FROM pg_schema WHERE schemaname NOT IN ('pg_catalog', 'information_schema', 'public') ORDER BY schemaname"
            );
            while (schemasRs.next()) {
                System.out.println("  - " + schemasRs.getString(1));
            }
            
            // Check all tables
            System.out.println("\n=== ALL TABLES ===");
            ResultSet tablesRs = stmt.executeQuery(
                "SELECT schemaname, tablename FROM pg_tables WHERE schemaname NOT IN ('pg_catalog', 'information_schema') ORDER BY schemaname, tablename"
            );
            while (tablesRs.next()) {
                System.out.println("  " + tablesRs.getString(1) + "." + tablesRs.getString(2));
            }
            
            // Check Flyway history
            System.out.println("\n=== FLYWAY MIGRATION HISTORY ===");
            try {
                ResultSet flywayRs = stmt.executeQuery(
                    "SELECT version, description, type, installed_on FROM flyway_schema_history ORDER BY installed_rank"
                );
                while (flywayRs.next()) {
                    System.out.println("  V" + flywayRs.getInt(1) + ": " + flywayRs.getString(2) + 
                                     " (" + flywayRs.getString(3) + ") - " + flywayRs.getTimestamp(4));
                }
            } catch (SQLException e) {
                System.out.println("  Flyway history table not found: " + e.getMessage());
            }
            
            System.out.println("\n✓ Connection successful!");
        } catch (SQLException e) {
            System.err.println("✗ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
