import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Properties;

public class VerifySchema {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        Properties props = new Properties();
        props.setProperty("user", "voixuser");
        props.setProperty("password", "voixpass123");
        
        try (Connection conn = DriverManager.getConnection(url, props);
             Statement stmt = conn.createStatement()) {
            
            System.out.println("====== VERIFYING TABLES IN PUBLIC SCHEMA ======");
            ResultSet rs = stmt.executeQuery("SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' ORDER BY table_name;");
            int count = 0;
            while (rs.next()) {
                System.out.println("Found table: " + rs.getString("table_name"));
                count++;
            }
            System.out.println("Total tables created: " + count);
            System.out.println("====== VERIFICATION COMPLETE ======");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
