import java.util.Scanner;

public class ATM {
    private Bank bank;
    private Scanner sc;

    public ATM(Bank bank) {
        this.bank = bank;
        sc = new Scanner(System.in);
    }

    public void start() {
        System.out.println("=== Welcome to ATM ===");

        System.out.print("Enter Account Number: ");
        String accNum = sc.nextLine();

        System.out.print("Enter PIN: ");
        String pin = sc.nextLine();

        Account account = bank.authenticate(accNum, pin);

        if (account != null) {
            System.out.println("Login successful!");
            showMenu(account);
        } else {
            System.out.println("Invalid account number or PIN.");
        }

        // save updates when program ends
        bank.saveAccounts();
    }

    private void showMenu(Account account) {
        int choice;
        do {
            System.out.println("\n=== ATM Menu ===");
            System.out.println("1. Check Balance");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Exit");
            System.out.print("Enter choice: ");
            choice = sc.nextInt();

            switch (choice) {
                case 1:
                    System.out.println("Your Balance: ₹" + account.getBalance());
                    break;
                case 2:
                    System.out.print("Enter deposit amount: ");
                    double dep = sc.nextDouble();
                    account.deposit(dep);
                    System.out.println("Deposited successfully!");
                    break;
                case 3:
                    System.out.print("Enter withdrawal amount: ");
                    double w = sc.nextDouble();
                    if (account.withdraw(w)) {
                        System.out.println("Withdrawn successfully!");
                    } else {
                        System.out.println("Insufficient balance!");
                    }
                    break;
                case 4:
                    System.out.println("Thank you for using ATM!");
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        } while (choice != 4);
    }
}

