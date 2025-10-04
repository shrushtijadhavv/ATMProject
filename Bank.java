import java.io.*;
import java.util.*;

public class Bank {
    private ArrayList<Account> accounts;
    private String fileName = "../accounts.txt";  // go one level up (since src is inside)

    public Bank() {
        accounts = new ArrayList<>();
        loadAccounts();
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
    public void saveAccounts() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(fileName))) {
            for (Account acc : accounts) {
                pw.println(acc.toFileString());
            }
        } catch (IOException e) {
            System.out.println("Error saving accounts: " + e.getMessage());
        }
    }

    // Authenticate account
    public Account authenticate(String accNum, String pin) {
        for (Account acc : accounts) {
            if (acc.getAccountNumber().equals(accNum) && acc.validatePin(pin)) {
                return acc;
            }
        }
        return null;
    }
}