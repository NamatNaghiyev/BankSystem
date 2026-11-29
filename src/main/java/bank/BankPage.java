package bank;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

final class BankPage {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Baku"));

    static String render(List<Account> accounts, Account selected, List<BankService.Entry> history,
                         Map<String, String> query, String token) {
        StringBuilder html = new StringBuilder("""
                <!doctype html><html lang="az"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width,initial-scale=1">
                <title>Lokal Bank · Hesablar</title><link rel="stylesheet" href="/style.css"></head>
                <body><header><div class="wrap brand"><span class="mark" aria-hidden="true">₼</span>Lokal Bank</div></header>
                <main class="wrap"><div class="heading"><h1>Hesablar</h1><a class="button" href="#yeni">+ Yeni hesab</a></div>
                """);
        if (query.containsKey("error")) html.append("<p role='alert' class='notice error'>").append(esc(query.get("error"))).append("</p>");
        else if (query.containsKey("ok")) html.append("<p role='status' class='notice'>").append(esc(query.get("ok"))).append("</p>");

        if (selected == null) {
            html.append("<section class='panel empty'><h2>İlk hesabını aç</h2><p>Aşağıda hesab nömrəsini və sahibinin adını daxil et.</p></section>");
        } else {
            String number = selected.getAccountNumber();
            html.append("<div class='grid'><section class='balance'><form action='/' method='get'>")
                    .append("<label for='selector'>Aktiv hesab</label><div class='row'><select id='selector' name='account'>");
            for (Account a : accounts) {
                html.append("<option value='").append(esc(a.getAccountNumber())).append("'")
                        .append(a.getAccountNumber().equals(number) ? " selected" : "").append(">")
                        .append(esc(a.getAccountNumber())).append(" · ").append(esc(a.getOwnerName())).append("</option>");
            }
            html.append("</select><button class='outline'>Göstər</button></div></form>")
                    .append("<div class='money'><span>Cari balans</span><strong>")
                    .append(Main.azn(selected.getBalanceInQepik())).append("</strong></div><div class='holder'>")
                    .append(esc(selected.getOwnerName())).append(" · ").append(esc(number)).append("</div></section>");
            String action = query.getOrDefault("action", "deposit");
            if (!List.of("deposit", "withdraw", "transfer").contains(action)) action = "deposit";
            html.append("<section class='panel'><h2>Əməliyyat et</h2><nav aria-label='Əməliyyat növü'>");
            for (String op : List.of("deposit", "withdraw", "transfer")) {
                html.append("<a ").append(op.equals(action) ? "aria-current='page' " : "")
                        .append("href='/?account=").append(WebMain.encode(number)).append("&amp;action=")
                        .append(op).append("'>").append(label(op)).append("</a>");
            }
            html.append("</nav><form method='post' action='/operation'>").append(hidden("token", token))
                    .append(hidden("account", number)).append(hidden("action", action));
            if (action.equals("transfer")) {
                html.append("<label for='recipient'>Qəbul edən hesab</label><select id='recipient' name='receiver' required>")
                        .append("<option value=''>Hesab seç</option>");
                for (Account a : accounts) {
                    if (a.getAccountNumber().equals(number)) continue;
                    html.append("<option value='").append(esc(a.getAccountNumber())).append("'>")
                            .append(esc(a.getAccountNumber())).append(" · ").append(esc(a.getOwnerName())).append("</option>");
                }
                html.append("</select>");
                if (accounts.size() == 1) html.append("<p>Köçürmə üçün əvvəlcə ikinci hesabı yarat.</p>");
            }
            html.append("<label for='amount'>Məbləğ (AZN)</label><input id='amount' name='amount' inputmode='decimal' placeholder='0,00' required>")
                    .append("<button class='primary'").append(action.equals("transfer") && accounts.size() == 1 ? " disabled" : "")
                    .append(">").append(switch (action) {
                        case "transfer" -> "Köçür";
                        case "withdraw" -> "Pul çıxar";
                        default -> "Pul yatır";
                    }).append("</button></form></section></div>");
            html.append("<section class='panel history'><h2>Əməliyyat tarixçəsi</h2>");
            if (history.isEmpty()) html.append("<p>Bu hesab üzrə hələ əməliyyat yoxdur.</p>");
            else {
                html.append("<div class='scroll'><table><thead><tr><th>Tarix (Bakı)</th><th>Əməliyyat</th><th>Göndərən</th><th>Alan</th><th>Məbləğ</th></tr></thead><tbody>");
                for (var e : history) {
                    boolean incoming = number.equals(e.receiver());
                    html.append("<tr><td>").append(TIME.format(e.time())).append("</td><td>").append(label(e.kind().toLowerCase(java.util.Locale.ROOT)))
                            .append("</td><td>").append(esc(e.sender() == null ? "Kassa" : e.sender())).append("</td><td>")
                            .append(esc(e.receiver() == null ? "Kassa" : e.receiver())).append("</td><td class='")
                            .append(incoming ? "in" : "out").append("'>").append(incoming ? "+" : "−")
                            .append(Main.azn(e.amount())).append("</td></tr>");
                }
                html.append("</tbody></table></div>");
            }
            html.append("</section>");
        }
        return html.append("<section class='panel' id='yeni'><h2>Yeni hesab</h2><form class='new' method='post' action='/operation'>")
                .append(hidden("token", token)).append(hidden("action", "create")).append("""
                        <div><label for="number">Hesab nömrəsi</label><input id="number" name="account" placeholder="Az001" required></div>
                        <div><label for="owner">Hesab sahibinin adı</label><input id="owner" name="owner" required></div>
                        <button class="primary">Hesab yarat</button></form></section></main></body></html>
                        """).toString();
    }

    private static String label(String op) {
        return switch (op) {
            case "deposit" -> "Mədaxil";
            case "withdraw" -> "Məxaric";
            case "transfer" -> "Köçürmə";
            default -> op;
        };
    }

    private static String hidden(String name, String value) {
        return "<input type='hidden' name='" + name + "' value='" + esc(value) + "'>";
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
