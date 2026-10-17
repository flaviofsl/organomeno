package br.com.organomemo;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@EnabledIfSystemProperty(named = "rbac.browser", matches = "true")
class RbacBrowserTest {
    @TestHTTPResource("/") URI backend;

    @Test void fluxoCompletoNoBancoIsolado() throws Exception {
        Path script = Path.of("../frontend/scripts/rbac.e2e.cjs").toAbsolutePath().normalize();
        if (!Files.exists(script)) script = Path.of("frontend/scripts/rbac.e2e.cjs").toAbsolutePath();
        Path log = Files.createTempFile("organomeno-rbac-browser-", ".log");
        ProcessBuilder builder = new ProcessBuilder("node", script.toString()).redirectErrorStream(true).redirectOutput(log.toFile());
        builder.environment().put("RBAC_TEST_BACKEND", backend.getScheme() + "://" + backend.getHost() + ":" + backend.getPort());
        builder.environment().put("RBAC_SCREENSHOT", System.getProperty("java.io.tmpdir") + "/organomeno-rbac-perfis.png");
        Process process = builder.start();
        try {
            assertTrue(process.waitFor(55, TimeUnit.SECONDS), "Teste de navegador excedeu 55 segundos.");
            assertEquals(0, process.exitValue(), Files.readString(log));
            System.out.println(Files.readString(log));
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
