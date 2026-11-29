package bank;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;

public class WebMain {
    private final BankService bank;
    private final LinkedHashSet<String> openForms = new LinkedHashSet<>();
    private final byte[] stylesheet;

    WebMain(BankService bank) throws IOException {
        this.bank = bank;
        try (var resource = WebMain.class.getResourceAsStream("/web/style.css")) {
            if (resource == null) throw new IOException("web/style.css tapılmadı. Layihəni Maven ilə aç.");
            stylesheet = resource.readAllBytes();
        }
    }

    public static void main(String[] args) {
        try {
            BankService bank = new BankService();
            bank.getAccountCount();
            int port = Integer.parseInt(System.getenv().getOrDefault("BANK_WEB_PORT", "8080"));
            if (port < 1 || port > 65535) throw new IllegalArgumentException("BANK_WEB_PORT 1–65535 arasında olmalıdır.");
            new WebMain(bank).start(port);
        } catch (Exception ex) {
            System.err.println("Sayt başlamadı: " + ex.getMessage());
        }
    }

    void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", this::handle);
        server.start();
        System.out.println("Brauzerdə aç: http://127.0.0.1:" + port + "/");
    }

    private void handle(HttpExchange x) throws IOException {
        try (x) {
            int port = x.getLocalAddress().getPort();
            String host = x.getRequestHeaders().getFirst("Host");
            if (!(("localhost:" + port).equalsIgnoreCase(host) || ("127.0.0.1:" + port).equals(host))) {
                sendText(x, 403, "Yalnız lokal bağlantı qəbul edilir.");
                return;
            }
            x.getResponseHeaders().set("Cache-Control", "no-store");
            x.getResponseHeaders().set("Content-Security-Policy",
                    "default-src 'none'; style-src 'self'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'");
            String path = x.getRequestURI().getPath();
            String method = x.getRequestMethod();
            try {
                if (path.equals("/") && method.equals("GET")) {
                    Map<String, String> query = parse(x.getRequestURI().getRawQuery());
                    var accounts = bank.listAccounts();
                    String selected = query.get("account");
                    var account = accounts.stream().filter(a -> a.getAccountNumber().equals(selected)).findFirst()
                            .orElse(accounts.isEmpty() ? null : accounts.get(0));
                    var history = account == null ? java.util.List.<BankService.Entry>of()
                            : bank.recentHistory(account.getAccountNumber());
                    String page = BankPage.render(accounts, account, history, query, newForm());
                    send(x, 200, "text/html", page.getBytes(StandardCharsets.UTF_8));
                } else if (path.equals("/style.css") && method.equals("GET")) {
                    send(x, 200, "text/css", stylesheet);
                } else if (path.equals("/operation") && method.equals("POST")) {
                    change(x);
                } else {
                    sendText(x, 404, "Səhifə tapılmadı.");
                }
            } catch (SQLException ex) {
                System.err.println("PostgreSQL: " + ex.getMessage());
                sendText(x, 503, "Baza ilə əlaqə zamanı xəta yarandı. Ana səhifəyə qayıdıb əməliyyat tarixçəsini yoxla.");
            } catch (IllegalArgumentException ex) {
                sendText(x, 400, "Sorğunun formatını yoxla.");
            }
        }
    }

    private void change(HttpExchange x) throws IOException, SQLException {
        byte[] bytes = x.getRequestBody().readNBytes(65537);
        if (bytes.length > 65536) {
            sendText(x, 413, "Forma həddən artıq uzundur.");
            return;
        }
        var form = parse(new String(bytes, StandardCharsets.UTF_8));
        String number = form.getOrDefault("account", "").strip();
        String action = form.getOrDefault("action", "");
        if (!openForms.remove(form.get("token"))) {
            redirect(x, number, "", "Forma artıq işlənib və ya köhnəlib. Balansı və tarixçəni yoxla.", true);
            return;
        }
        try {
            String message;
            switch (action) {
                case "create" -> {
                    if (!bank.createAccount(number, form.get("owner"))) {
                        throw new IllegalArgumentException("Bu hesab nömrəsi artıq mövcuddur.");
                    }
                    message = "Hesab yaradıldı.";
                }
                case "deposit", "withdraw", "transfer" -> {
                    long amount = Main.qepik(form.getOrDefault("amount", "").strip());
                    if (action.equals("deposit")) bank.deposit(number, amount);
                    else if (action.equals("withdraw")) bank.withdraw(number, amount);
                    else bank.transfer(number, form.getOrDefault("receiver", "").strip(), amount);
                    message = "Əməliyyat tamamlandı.";
                }
                default -> throw new IllegalArgumentException("Əməliyyat növünü seç.");
            }
            redirect(x, number, action, message, false);
        } catch (IllegalArgumentException ex) {
            redirect(x, number, action, ex.getMessage(), true);
        }
    }

    // Serverin standart icraçısı sorğuları ardıcıl emal edir.
    private String newForm() {
        if (openForms.size() >= 1024) openForms.remove(openForms.iterator().next());
        String token = UUID.randomUUID().toString();
        openForms.add(token);
        return token;
    }

    private static void redirect(HttpExchange x, String number, String action, String message, boolean error) throws IOException {
        String path = "/?account=" + encode(number) + "&action=" + encode(action) + "&"
                + (error ? "error=" : "ok=") + encode(message);
        x.getResponseHeaders().set("Location", path);
        x.sendResponseHeaders(303, -1);
    }

    static String encode(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private static Map<String, String> parse(String value) {
        Map<String, String> result = new HashMap<>();
        if (value != null && !value.isEmpty()) {
            for (String pair : value.split("&")) {
                String[] parts = pair.split("=", 2);
                if (parts.length == 2) result.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
            }
        }
        return result;
    }

    private static void sendText(HttpExchange x, int status, String text) throws IOException {
        send(x, status, "text/plain", text.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange x, int status, String type, byte[] data) throws IOException {
        x.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        x.sendResponseHeaders(status, data.length);
        x.getResponseBody().write(data);
    }
}
