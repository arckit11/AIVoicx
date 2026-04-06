import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class CheckDatabase {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        String user = "voixuser";
        String password = "voixpass123";
        
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            System.out.println("✓ Database connected successfully");
            
            // Check if flyway table exists
            try (Statement stmt = conn.createStatement()) {
                ResultSet rs = stmt.executeQuery(
                    "SELECT EXISTS(SELECT 1 FROM information_schema.tables WHERE table_name='flyway_schema_history')"
                );
                rs.next();
                boolean flywayExists = rs.getBoolean(1);
                System.out.println("Flyway schema history table exists: " + flywayExists);
                
                if (flywayExists) {
                    // Show flyway history
                    System.out.println("\n--- Flyway Migration History ---");
                    rs = stmt.executeQuery(
                        "SELECT version, description, type, success, installed_on FROM flyway_schema_history ORDER BY installed_rank"
                    );
                    while (rs.next()) {
                        System.out.println(String.format(
                            "V%s | %s | Type: %s | Success: %s | Installed: %s",
                            rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBoolean(4), rs.getTimestamp(5)
                        ));
                    }
                }
                
                // List all tables
                System.out.println("\n--- Public Schema Tables ---");
                rs = stmt.executeQuery("SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename");
                while (rs.next()) {
                    System.out.println("- " + rs.getString(1));
                }
                
                // List all schemas
                System.out.println("\n--- Custom Schemas ---");
                rs = stmt.executeQuery("SELECT schemaname FROM information_schema.schemata WHERE schemaname NOT IN ('pg_catalog', 'information_schema', 'public') ORDER BY schemaname");
                while (rs.next()) {
                    System.out.println("- " + rs.getString(1));
                }
            }
        } catch (Exception e) {
            System.err.println("✗ Database connection failed:");
            e.printStackTrace();
        }
    }
}
