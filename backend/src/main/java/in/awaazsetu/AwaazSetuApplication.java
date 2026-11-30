package in.awaazsetu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.URI;

@SpringBootApplication
public class AwaazSetuApplication {
    public static void main(String[] args) {
        useHostedDatabaseUrl();
        SpringApplication.run(AwaazSetuApplication.class, args);
    }

    /** Render/Railway/Heroku give DATABASE_URL=postgres://user:pass@host:port/db – convert it to JDBC settings. */
    static void useHostedDatabaseUrl() {
        String url = System.getenv("DATABASE_URL");
        if (url == null || !(url.startsWith("postgres://") || url.startsWith("postgresql://"))) return;
        URI u = URI.create(url.replaceFirst("^postgres(ql)?://", "http://"));
        String[] creds = u.getUserInfo().split(":", 2);
        int port = u.getPort() == -1 ? 5432 : u.getPort();
        System.setProperty("spring.datasource.url", "jdbc:postgresql://" + u.getHost() + ":" + port + u.getPath());
        System.setProperty("spring.datasource.username", creds[0]);
        System.setProperty("spring.datasource.password", creds.length > 1 ? creds[1] : "");
    }
}
