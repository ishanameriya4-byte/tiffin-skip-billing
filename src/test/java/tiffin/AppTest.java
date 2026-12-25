package tiffin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs the real app on a free port with an empty database and a fixed clock. */
class AppTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 10);
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private Tomcat tomcat;
    private Path database;
    private String base;

    /** A separate browser session. */
    private class Browser {
        private final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).build();

        HttpResponse<String> get(String path) throws Exception {
            return client.send(HttpRequest.newBuilder(URI.create(base + path)).build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> post(String path, String... fields) throws Exception {
            Matcher token = Pattern.compile("name=\"csrf\" value=\"([^\"]+)\"").matcher(get("/").body());
            StringBuilder body = new StringBuilder("csrf=" + (token.find() ? token.group(1) : ""));
            for (int i = 0; i < fields.length; i += 2) {
                body.append('&').append(fields[i]).append('=').append(URLEncoder.encode(fields[i + 1], StandardCharsets.UTF_8));
            }
            return send(path, body.toString());
        }

        HttpResponse<String> send(String path, String body) throws Exception {
            return client.send(HttpRequest.newBuilder(URI.create(base + path))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    @BeforeEach
    void start() throws Exception {
        database = Files.createTempFile("tiffin", ".db");
        Database.useFile(database.toString());
        setTime(LocalTime.of(7, 0));
        tomcat = Main.start(0);
        base = "http://127.0.0.1:" + tomcat.getConnector().getLocalPort();
    }

    @AfterEach
    void stop() throws Exception {
        tomcat.stop();
        tomcat.destroy();
        Files.deleteIfExists(database);
    }

    private static void setTime(LocalTime time) {
        Web.clock = Clock.fixed(TODAY.atTime(time).atZone(INDIA).toInstant(), INDIA);
    }

    private Browser provider() throws Exception {
        Browser provider = new Browser();
        provider.post("/setup", "name", "Meena", "email", "meena@example.com", "password", "password123");
        provider.post("/login", "email", "meena@example.com", "password", "password123");
        return provider;
    }

    private Browser customer(Browser provider, String name) throws Exception {
        String email = "customer@example.com";
        provider.post("/provider", "action", "add", "name", name, "email", email, "password", "password123",
                "price", "80", "start", TODAY.toString());
        Browser customer = new Browser();
        customer.post("/login", "email", email, "password", "password123");
        return customer;
    }

    @Test
    void skippingChangesTheMealCountAndTheBill() throws Exception {
        Browser provider = provider();
        Browser customer = customer(provider, "Asha");
        assertTrue(provider.get("/provider").body().contains("1 meal to cook"));

        assertTrue(customer.post("/meals", "action", "skip", "date", TODAY.toString()).body().contains("Meal skipped"));
        assertTrue(provider.get("/provider").body().contains("0 meals to cook"));
        setTime(LocalTime.of(9, 0));
        assertTrue(customer.get("/meals").body().contains("0 meals served"));
    }

    @Test
    void skippedMealCanBeBroughtBackBeforeCutOff() throws Exception {
        Browser customer = customer(provider(), "Asha");
        customer.post("/meals", "action", "skip", "date", TODAY.toString());
        assertTrue(customer.post("/meals", "action", "undo", "date", TODAY.toString()).body().contains("Your meal is back on"));
        setTime(LocalTime.of(8, 0));
        assertTrue(customer.get("/meals").body().contains("1 meal served"));
    }

    @Test
    void lateSkipIsRefusedEvenIfTheFormIsSent() throws Exception {
        Browser customer = customer(provider(), "Asha");
        setTime(LocalTime.of(8, 0));
        for (String date : new String[] {TODAY.toString(), TODAY.minusDays(1).toString(), "", "soon"}) {
            customer.post("/meals", "action", "skip", "date", date);
        }
        assertTrue(new SkipDao().datesFor(new UserDao().findByEmail("customer@example.com").id()).isEmpty());
    }

    @Test
    void customerAddedAfterCutOffDoesNotPayForToday() throws Exception {
        Browser provider = provider();
        setTime(LocalTime.of(9, 0));
        assertTrue(provider.get("/provider").body().contains("name=\"start\" min=\"" + TODAY.plusDays(1)));
        for (LocalDate wrong : new LocalDate[] {TODAY, TODAY.minusDays(1), TODAY.plusYears(5)}) {
            provider.post("/provider", "action", "add", "name", "Asha", "email", "a@example.com",
                    "password", "password123", "price", "80", "start", wrong.toString());
        }
        assertEquals(null, new UserDao().findByEmail("a@example.com"));
        provider.post("/provider", "action", "add", "name", "Asha", "email", "a@example.com",
                "password", "password123", "price", "80", "start", TODAY.plusDays(1).toString());
        assertEquals(TODAY.plusDays(1), new UserDao().findByEmail("a@example.com").startDate());
        assertTrue(provider.get("/provider").body().contains("0 meals to cook"));
    }

    @Test
    void secondCopyOnTheSamePortIsRefused() {
        int port = tomcat.getConnector().getLocalPort();
        assertThrows(IllegalStateException.class, () -> Main.start(port));
    }

    @Test
    void customerCannotOpenProviderPage() throws Exception {
        Browser customer = customer(provider(), "Asha");
        assertEquals(404, customer.get("/provider").statusCode());
        assertEquals(404, customer.post("/provider", "action", "stop", "id", "2").statusCode());
        assertTrue(new Browser().get("/provider").body().contains("<h1>Log in</h1>"));
    }

    @Test
    void setupWorksOnlyOnce() throws Exception {
        provider();
        new Browser().post("/setup", "name", "X", "email", "x@example.com", "password", "password123");
        assertEquals(null, new UserDao().findByEmail("x@example.com"));
    }

    @Test
    void formsWithoutTheTokenAreRefused() throws Exception {
        assertEquals(403, new Browser().send("/setup", "name=X&email=x@example.com&password=password123").statusCode());
    }

    @Test
    void stoppedCustomerGetsNoMoreMeals() throws Exception {
        Browser provider = provider();
        customer(provider, "Asha");
        int id = new UserDao().findByEmail("customer@example.com").id();
        provider.post("/provider", "action", "stop", "id", String.valueOf(id));
        assertTrue(provider.get("/provider").body().contains("1 meal to cook"));
        assertTrue(provider.get("/provider?date=" + TODAY.plusDays(1)).body().contains("0 meals to cook"));
    }

    @Test
    void wrongInputIsRefusedAndNamesAreEscaped() throws Exception {
        Browser provider = provider();
        assertTrue(provider.post("/provider", "action", "add", "name", "B", "email", "b@example.com",
                "password", "password123", "price", "-5").body().contains("whole number"));
        customer(provider, "<script>x</script>");
        String page = provider.get("/provider").body();
        assertFalse(page.contains("<script>x"));
        assertTrue(page.contains("&lt;script&gt;x"));
        assertTrue(new Browser().post("/login", "email", "meena@example.com", "password", "wrong").body()
                .contains("Wrong email or password"));
        assertFalse(new UserDao().findByEmail("meena@example.com").passwordHash().contains("password123"));
    }
}
