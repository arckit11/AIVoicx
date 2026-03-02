import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class InitSchema {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        Properties props = new Properties();
        props.setProperty("user", "voixuser");
        props.setProperty("password", "voixpass123");
        props.setProperty("options", "-c timezone=UTC");
        
        try (Connection conn = DriverManager.getConnection(url, props);
             Statement stmt = conn.createStatement()) {
            
            System.out.println("Executing create_tables.sql...");
            String createTables = Files.readString(Path.of("c:\\voixnova\\core-platform\\src\\main\\resources\\db\\migration\\create_tables.sql"));
            stmt.execute(createTables);
            System.out.println("create_tables.sql executed successfully.");
            
            System.out.println("Executing enable_rls.sql...");
            String enableRls = Files.readString(Path.of("c:\\voixnova\\core-platform\\src\\main\\resources\\db\\migration\\enable_rls.sql"));
            stmt.execute(enableRls);
            System.out.println("enable_rls.sql executed successfully.");
            
            System.out.println("====== SCHEMA INITIALIZATION SUCCESSFUL ======");
        } catch (Exception e) {
            System.out.println("====== SCHEMA INITIALIZATION FAILED ======");
            e.printStackTrace();
        }
    }
}
