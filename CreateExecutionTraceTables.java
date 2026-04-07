import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class CreateExecutionTraceTables {
    public static void main(String[] args) throws Exception {
        Class.forName("org.postgresql.Driver");

        String url = "jdbc:postgresql://103.86.177.181:5435/voixdb";
        String user = "voixuser";
        String password = "voixpass123";

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS execution_traces (
                        id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                        execution_id    VARCHAR(255) NOT NULL UNIQUE,
                        session_id      VARCHAR(255) NOT NULL,
                        tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
                        user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        total_steps     INTEGER DEFAULT 0,
                        completed_steps INTEGER DEFAULT 0,
                        failed_steps    INTEGER DEFAULT 0,
                        status          VARCHAR(32) NOT NULL DEFAULT 'RECORDING',
                        started_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
                        completed_at    TIMESTAMPTZ,
                        replayed_at     TIMESTAMPTZ,
                        created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
                        updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
                    )
                    """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_traces_execution_id ON execution_traces (execution_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_traces_session_id ON execution_traces (session_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_traces_tenant_user ON execution_traces (tenant_id, user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_traces_status ON execution_traces (status)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_traces_started_at ON execution_traces (started_at)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_traces_replayed_at ON execution_traces (replayed_at)");

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS execution_step_logs (
                        id             VARCHAR(64) PRIMARY KEY,
                        execution_id   VARCHAR(255) NOT NULL,
                        step_number    INTEGER NOT NULL,
                        step_name      VARCHAR(255) NOT NULL,
                        timestamp      TIMESTAMPTZ NOT NULL DEFAULT now(),
                        status         VARCHAR(32) NOT NULL,
                        input_payload  TEXT,
                        output_payload TEXT,
                        error_message  TEXT,
                        session_id     VARCHAR(255),
                        agent_id       VARCHAR(255)
                    )
                    """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_step_logs_execution_id ON execution_step_logs (execution_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_step_logs_step_number ON execution_step_logs (execution_id, step_number)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_execution_step_logs_session_id ON execution_step_logs (session_id)");

            System.out.println("Execution trace tables are ready.");
        }
    }
}
