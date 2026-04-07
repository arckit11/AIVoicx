import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class QueryExecutionTables {
    public static void main(String[] args) throws Exception {
        Class.forName("org.postgresql.Driver");

        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        String user = "voixuser";
        String password = "voixpass123";

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {

            System.out.println("=== execution_traces ===");
            ResultSet traces = stmt.executeQuery("""
                    SELECT execution_id, session_id, status, total_steps, completed_steps, failed_steps, created_at
                    FROM execution_traces
                    ORDER BY created_at DESC
                    LIMIT 5
                    """);
            while (traces.next()) {
                System.out.println(
                        traces.getString("execution_id") + " | "
                                + traces.getString("session_id") + " | "
                                + traces.getString("status") + " | total=" + traces.getInt("total_steps")
                                + " | completed=" + traces.getInt("completed_steps")
                                + " | failed=" + traces.getInt("failed_steps")
                                + " | created=" + traces.getTimestamp("created_at"));
            }

            System.out.println("\n=== execution_step_logs ===");
            ResultSet steps = stmt.executeQuery("""
                    SELECT execution_id, step_number, step_name, status, session_id, agent_id, timestamp
                    FROM execution_step_logs
                    ORDER BY timestamp DESC
                    LIMIT 10
                    """);
            while (steps.next()) {
                System.out.println(
                        steps.getString("execution_id") + " | step=" + steps.getInt("step_number")
                                + " | " + steps.getString("step_name")
                                + " | " + steps.getString("status")
                                + " | session=" + steps.getString("session_id")
                                + " | agent=" + steps.getString("agent_id")
                                + " | timestamp=" + steps.getTimestamp("timestamp"));
            }
        }
    }
}
