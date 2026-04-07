import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class QueryAuditEvents {
    public static void main(String[] args) throws Exception {
        Class.forName("org.postgresql.Driver");

        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        String user = "voixuser";
        String password = "voixpass123";

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {

            ResultSet rs = stmt.executeQuery("""
                    SELECT execution_id, session_id, event_category, event_type, step_name, status, agent_id, timestamp
                    FROM audit_events
                    ORDER BY timestamp DESC
                    LIMIT 10
                    """);

            while (rs.next()) {
                System.out.println(
                        rs.getString("execution_id") + " | "
                                + rs.getString("session_id") + " | "
                                + rs.getString("event_category") + " | "
                                + rs.getString("event_type") + " | "
                                + rs.getString("step_name") + " | "
                                + rs.getString("status") + " | "
                                + rs.getString("agent_id") + " | "
                                + rs.getTimestamp("timestamp"));
            }
        }
    }
}
