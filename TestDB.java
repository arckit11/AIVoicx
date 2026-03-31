import java.sql.DriverManager;
import java.sql.Connection;
public class TestDB {
    public static void main(String[] args) throws Exception {
        System.out.println("Connecting to JDBC...");
        Connection c = DriverManager.getConnection("jdbc:postgresql://103.86.177.181:5435/voixdb", "voixuser", "voixpass123");
        System.out.println("Success JDBC!");
        c.close();
    }
}
