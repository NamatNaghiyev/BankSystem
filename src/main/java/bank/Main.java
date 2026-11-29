package bank;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        BankService bank = new BankService();
        try {
            System.out.println("PostgreSQL bağlantısı quruldu. Hesab sayı: " + bank.getAccountCount());
        } catch (SQLException | IllegalStateException ex) {
            System.out.println("Başlamaq alınmadı: " + ex.getMessage());
            System.out.println("README.md faylındakı baza, sxem və bağlantı addımlarını yoxla.");
            return;
        }

        try (Scanner input = new Scanner(System.in)) {
            while (true) {
                System.out.println("\n1 Hesab yarat | 2 Balans | 3 Mədaxil | 4 Məxaric | 5 Köçürmə | 6 Tarixçə | 0 Çıxış");
                try {
                    switch (ask(input, "Seçim")) {
                        case "0" -> { return; }
                        case "1" -> {
                            boolean created = bank.createAccount(ask(input, "Hesab nömrəsi"), ask(input, "Sahibinin adı"));
                            System.out.println(created ? "Hesab yaradıldı." : "Bu nömrə artıq mövcuddur.");
                        }
                        case "2" -> {
                            Account account = bank.findAccount(ask(input, "Hesab nömrəsi"));
                            System.out.println(account == null ? "Hesab tapılmadı." :
                                    account.getOwnerName() + " | " + azn(account.getBalanceInQepik()));
                        }
                        case "3" -> {
                            bank.deposit(ask(input, "Hesab nömrəsi"), amount(input));
                            System.out.println("Mədaxil edildi.");
                        }
                        case "4" -> {
                            bank.withdraw(ask(input, "Hesab nömrəsi"), amount(input));
                            System.out.println("Pul çıxarıldı.");
                        }
                        case "5" -> {
                            bank.transfer(ask(input, "Göndərən hesab"), ask(input, "Alan hesab"), amount(input));
                            System.out.println("Köçürmə tamamlandı.");
                        }
                        case "6" -> {
                            String number = ask(input, "Hesab nömrəsi");
                            if (bank.findAccount(number) == null) {
                                System.out.println("Hesab tapılmadı.");
                                break;
                            }
                            var entries = bank.recentHistory(number);
                            if (entries.isEmpty()) System.out.println("Hələ əməliyyat yoxdur.");
                            for (var e : entries) {
                                System.out.printf("#%d | %s | %s | %s → %s | %s%n", e.id(), e.time(),
                                        e.kind(), e.sender() == null ? "Kassa" : e.sender(),
                                        e.receiver() == null ? "Kassa" : e.receiver(), azn(e.amount()));
                            }
                        }
                        default -> System.out.println("Menyudan 0–6 arasında seçim et.");
                    }
                } catch (IllegalArgumentException ex) {
                    System.out.println(ex.getMessage());
                } catch (SQLException ex) {
                    System.out.println("Baza xətası: " + ex.getMessage());
                    System.out.println("Əməliyyatı təkrarlamazdan əvvəl balansı və tarixçəni yoxla.");
                } catch (NoSuchElementException ex) {
                    return;
                }
            }
        }
    }

    private static String ask(Scanner input, String prompt) {
        System.out.print(prompt + ": ");
        return input.nextLine().strip();
    }

    private static long amount(Scanner input) {
        return qepik(ask(input, "Məbləğ (AZN, məsələn 12,50)"));
    }

    static long qepik(String value) {
        if (!value.matches("[0-9]+([.,][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Məbləği 12 və ya 12,50 formasında daxil et.");
        }
        try {
            long qepik = new BigDecimal(value.replace(',', '.')).movePointRight(2).longValueExact();
            if (qepik == 0) throw new IllegalArgumentException("Məbləğ sıfırdan böyük olmalıdır.");
            return qepik;
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Məbləğ həddən artıq böyükdür.");
        }
    }

    static String azn(long qepik) {
        return BigDecimal.valueOf(qepik, 2).toPlainString() + " AZN";
    }
}
