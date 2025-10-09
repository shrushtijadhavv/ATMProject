import java.io.*;
import java.util.*;

public class Bank {
    private final ArrayList<Account> accounts;
    private final String fileName;

    public Bank() {
        accounts = new ArrayList<>();
        fileName = resolveAccountsFilePath();
        loadAccounts();
    }

    private String resolveAccountsFilePath() {
        String[] candidates = new String[] {"accounts.txt", "./accounts.txt", "../accounts.txt"};
        for (String candidate : candidates) {
            File f = new File(candidate);
            if (f.exists() && f.isFile()) {
                return candidate;
            }
        }
        return "accounts.txt";
    }

    // Load accounts from file
    private void loadAccounts() {
        try (BufferedReader br = new BufferedReader(new FileReader(fileName))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] data = line.split("\\|");
                if (data.length == 3) {
                    String accNum = data[0];
                    String pin = data[1];
                    double balance = Double.parseDouble(data[2]);
                    accounts.add(new Account(accNum, pin, balance));
                }
            }
        } catch (IOException e) {
            System.out.println("Error loading accounts: " + e.getMessage());
        }
    }

    // Save accounts back to file
    public synchronized void saveAccounts() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(fileName))) {
            for (Account acc : accounts) {
                pw.println(acc.toFileString());
            }
        } catch (IOException e) {
            System.out.println("Error saving accounts: " + e.getMessage());
        }
    }

    // Authenticate account
    public synchronized Account authenticate(String accNum, String pin) {
        Account acc = getAccountByNumber(accNum);
        if (acc != null && acc.validatePin(pin)) {
            return acc;
        }
        return null;
    }

    public synchronized Account getAccountByNumber(String accountNumber) {
        for (Account acc : accounts) {
            if (acc.getAccountNumber().equals(accountNumber)) {
                return acc;
            }
        }
        return null;
    }

    public synchronized double getBalance(String accountNumber) {
        Account acc = getAccountByNumber(accountNumber);
        return acc != null ? acc.getBalance() : -1;
    }

    public synchronized boolean deposit(String accountNumber, double amount) {
        if (amount <= 0) return false;
        Account acc = getAccountByNumber(accountNumber);
        if (acc == null) return false;
        acc.deposit(amount);
        saveAccounts();
        return true;
    }

    public synchronized boolean withdraw(String accountNumber, double amount) {
        if (amount <= 0) return false;
        Account acc = getAccountByNumber(accountNumber);
        if (acc == null) return false;
        boolean ok = acc.withdraw(amount);
        if (ok) saveAccounts();
        return ok;
    }

    public synchronized boolean transfer(String fromAccount, String toAccount, double amount) {
        if (amount <= 0) return false;
        Account from = getAccountByNumber(fromAccount);
        Account to = getAccountByNumber(toAccount);
        if (from == null || to == null) return false;
        if (!from.withdraw(amount)) return false;
        to.deposit(amount);
        saveAccounts();
        return true;
    }

    public synchronized boolean changePin(String accountNumber, String oldPin, String newPin) {
        if (newPin == null || newPin.length() < 4) return false;
        Account acc = getAccountByNumber(accountNumber);
        if (acc == null) return false;
        if (!acc.validatePin(oldPin)) return false;
        Account updated = new Account(accountNumber, newPin, acc.getBalance());
        int idx = accounts.indexOf(acc);
        accounts.set(idx, updated);
        saveAccounts();
        return true;
    }
}