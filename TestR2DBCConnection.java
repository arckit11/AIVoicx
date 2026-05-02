import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

public class TestR2DBCConnection {
    public static void main(String[] args) {
        // This would need to be run within Spring context
        // For now, just showing the configuration approach
        System.out.println("R2DBC Connection Test Configuration:");
        System.out.println("- URL: r2dbc:postgresql://103.86.177.181:5435/voixdb?tcpKeepAlives=true&connectTimeout=30s&socketTimeout=30s");
        System.out.println("- Pool max-size: 10");
        System.out.println("- Pool initial-size: 2");
        System.out.println("- Max idle time: 600s");
        System.out.println("- Max acquire time: 60s");
        System.out.println("- Circuit breaker enabled for resilience");
    }
}