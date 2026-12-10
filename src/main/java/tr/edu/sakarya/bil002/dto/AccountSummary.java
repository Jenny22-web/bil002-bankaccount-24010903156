package tr.edu.sakarya.bil002.dto;

public class AccountSummary {

    private final double totalDeposited;
    private final double totalWithdrawn;
    private final int transactionCount;

    public AccountSummary(double totalDeposited, double totalWithdrawn, int transactionCount) {
        this.totalDeposited = totalDeposited;
        this.totalWithdrawn = totalWithdrawn;
        this.transactionCount = transactionCount;
    }

    public double getTotalDeposited() {
        return totalDeposited;
    }

    public double getTotalWithdrawn() {
        return totalWithdrawn;
    }

    public int getTransactionCount() {
        return transactionCount;
    }
}
