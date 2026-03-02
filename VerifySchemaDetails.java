import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Properties;

public class VerifySchemaDetails {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        Properties props = new Properties();
        props.setProperty("user", "voixuser");
        props.setProperty("password", "voixpass123");
        
        try (Connection conn = DriverManager.getConnection(url, props);
             Statement stmt = conn.createStatement()) {
            
            System.out.println("====== VERIFYING CURRENT DB CONTEXT ======");
            ResultSet rs1 = stmt.executeQuery("SELECT current_database() as db, current_schema() as schema, current_user as usr, version() as v;");
            if (rs1.next()) {
                System.out.println("Connected Database : " + rs1.getString("db"));
                System.out.println("Connected Schema   : " + rs1.getString("schema"));
                System.out.println("Connected User     : " + rs1.getString("usr"));
                System.out.println("Postgres Version   : " + rs1.getString("v"));
            }
            
            System.out.println("\n====== VERIFYING TABLES IN PUBLIC SCHEMA ======");
            ResultSet rs = stmt.executeQuery("SELECT table_catalog, table_schema, table_name FROM information_schema.tables WHERE table_schema = 'public' ORDER BY table_name;");
            int count = 0;
            while (rs.next()) {
                System.out.println("Catalog: " + rs.getString("table_catalog") + ", Schema: " + rs.getString("table_schema") + ", Table: " + rs.getString("table_name"));
                count++;
            }
            System.out.println("Total tables created: " + count);
            System.out.println("====== VERIFICATION COMPLETE ======");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
