import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.Properties;
import java.util.TimeZone;

public class TestDB {
    public static void main(String[] args) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        System.out.println("Connecting to JDBC...");

        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        Properties props = new Properties();
        props.setProperty("user", "voixuser");
        props.setProperty("password", "voixpass123");
        props.setProperty("options", "-c TimeZone=UTC");

        try (Connection c = DriverManager.getConnection(url, props);
             ResultSet rs = c.createStatement().executeQuery(
                 "select current_database(), current_user, current_setting('TimeZone')")) {
            if (rs.next()) {
                System.out.println("Success JDBC!");
                System.out.println("Database: " + rs.getString(1));
                System.out.println("User: " + rs.getString(2));
                System.out.println("Session TimeZone: " + rs.getString(3));
            }
        }
    }
}
