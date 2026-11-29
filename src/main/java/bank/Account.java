package bank;

public class Account {
    private final String accountNumber;
    private final String ownerName;
    private long balanceInQepik;

    public Account(String accountNumber, String ownerName) {
        this(accountNumber, ownerName, 0);
    }

    Account(String accountNumber, String ownerName, long balanceInQepik) {
        if (accountNumber == null || accountNumber.isBlank() || ownerName == null || ownerName.isBlank()) {
            throw new IllegalArgumentException("Hesab nömrəsi və sahibinin adı tələb olunur.");
        }
        if (balanceInQepik < 0) throw new IllegalArgumentException("Balans mənfi ola bilməz.");
        this.accountNumber = accountNumber.strip();
        this.ownerName = ownerName.strip();
        this.balanceInQepik = balanceInQepik;
    }

    public String getAccountNumber() { return accountNumber; }
    public String getOwnerName() { return ownerName; }
    public long getBalanceInQepik() { return balanceInQepik; }

    public boolean deposit(long amountInQepik) {
        if (amountInQepik <= 0 || balanceInQepik > Long.MAX_VALUE - amountInQepik) return false;
        balanceInQepik += amountInQepik;
        return true;
    }

    public boolean withdraw(long amountInQepik) {
        if (amountInQepik <= 0 || amountInQepik > balanceInQepik) return false;
        balanceInQepik -= amountInQepik;
        return true;
    }

    public boolean transfer(Account receiver, long amountInQepik) {
        if (receiver == null || accountNumber.equals(receiver.accountNumber)) return false;
        if (amountInQepik <= 0 || amountInQepik > balanceInQepik) return false;
        if (!receiver.deposit(amountInQepik)) return false;
        balanceInQepik -= amountInQepik;
        return true;
    }
}
