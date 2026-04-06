import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class DescribeTable {
    public static void main(String[] args) throws Exception {
        Class.forName("org.postgresql.Driver");

        String tableName = args.length > 0 ? args[0] : "sessions";
        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        String user = "voixuser";
        String password = "voixpass123";

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {

            ResultSet rs = stmt.executeQuery("""
                    SELECT column_name, data_type, is_nullable
                    FROM information_schema.columns
                    WHERE table_schema = 'public' AND table_name = '%s'
                    ORDER BY ordinal_position
                    """.formatted(tableName));

            while (rs.next()) {
                System.out.println(rs.getString(1) + " | " + rs.getString(2) + " | nullable=" + rs.getString(3));
            }
        }
    }
}
