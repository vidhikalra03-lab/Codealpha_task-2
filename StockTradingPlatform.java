import java.io.*;
import java.util.*;

public class StockTradingPlatform {

    static class Stock {
        String symbol;
        String name;
        double price;

        Stock(String symbol, String name, double price) {
            this.symbol = symbol;
            this.name = name;
            this.price = price;
        }
    }

    static class Transaction {
        String type; // BUY or SELL
        String symbol;
        int qty;
        double price;

        Transaction(String type, String symbol, int qty, double price) {
            this.type = type;
            this.symbol = symbol;
            this.qty = qty;
            this.price = price;
        }

        String serialize() {
            return type + "," + symbol + "," + qty + "," + price;
        }

        static Transaction deserialize(String line) {
            String[] p = line.split(",");
            if (p.length != 4) return null;
            return new Transaction(p[0], p[1], Integer.parseInt(p[2]), Double.parseDouble(p[3]));
        }
    }

    static class Portfolio {
        double cashBalance;
        Map<String, Integer> holdings = new LinkedHashMap<>();
        List<Transaction> history = new ArrayList<>();

        Portfolio(double initialCash) {
            this.cashBalance = initialCash;
        }

        void buy(Stock stock, int qty) {
            double cost = stock.price * qty;
            if (qty <= 0) {
                System.out.println("Quantity must be positive.");
                return;
            }
            if (cost > cashBalance) {
                System.out.printf("Insufficient balance! Need %.2f, available %.2f%n", cost, cashBalance);
                return;
            }
            cashBalance -= cost;
            holdings.put(stock.symbol, holdings.getOrDefault(stock.symbol, 0) + qty);
            history.add(new Transaction("BUY", stock.symbol, qty, stock.price));
            System.out.printf("Bought %d shares of %s at %.2f%n", qty, stock.symbol, stock.price);
        }

        void sell(Stock stock, int qty) {
            int owned = holdings.getOrDefault(stock.symbol, 0);
            if (qty <= 0) {
                System.out.println("Quantity must be positive.");
                return;
            }
            if (qty > owned) {
                System.out.printf("Not enough shares! You own %d of %s%n", owned, stock.symbol);
                return;
            }
            double revenue = stock.price * qty;
            cashBalance += revenue;
            int remaining = owned - qty;
            if (remaining == 0) holdings.remove(stock.symbol);
            else holdings.put(stock.symbol, remaining);
            history.add(new Transaction("SELL", stock.symbol, qty, stock.price));
            System.out.printf("Sold %d shares of %s at %.2f%n", qty, stock.symbol, stock.price);
        }

        void printReport(Map<String, Stock> market, double initialCapital) {
            double holdingsValue = 0.0;
            System.out.println("\n================ PORTFOLIO REPORT ================");
            System.out.printf("Cash Balance   : %.2f%n", cashBalance);
            System.out.printf("%-8s %-8s %-12s %-12s%n", "Symbol", "Shares", "Price", "Value");
            System.out.println("------------------------------------------------");

            for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
                String sym = entry.getKey();
                int qty = entry.getValue();
                Stock s = market.get(sym);
                double price = (s != null) ? s.price : 0.0;
                double value = qty * price;
                holdingsValue += value;
                System.out.printf("%-8s %-8d %-12.2f %-12.2f%n", sym, qty, price, value);
            }

            double totalValue = cashBalance + holdingsValue;
            double pnl = totalValue - initialCapital;
            double pnlPct = (initialCapital == 0) ? 0 : (pnl / initialCapital) * 100.0;

            System.out.println("------------------------------------------------");
            System.out.printf("Holdings Value : %.2f%n", holdingsValue);
            System.out.printf("Total Equity   : %.2f%n", totalValue);
            System.out.printf("Profit / Loss  : %+.2f (%+.2f%%)%n", pnl, pnlPct);
            System.out.println("================================================");
        }

        void printHistory() {
            System.out.println("\n--- Transaction History ---");
            if (history.isEmpty()) {
                System.out.println("No transactions yet.");
                return;
            }
            for (int i = 0; i < history.size(); i++) {
                Transaction t = history.get(i);
                System.out.printf("%d. %-4s %-6s x%-4d @ %.2f%n", (i + 1), t.type, t.symbol, t.qty, t.price);
            }
        }

        void saveToFile(String filename) {
            try (PrintWriter out = new PrintWriter(new FileWriter(filename))) {
                out.println("CASH," + cashBalance);
                for (Map.Entry<String, Integer> e : holdings.entrySet()) {
                    out.println("HOLDING," + e.getKey() + "," + e.getValue());
                }
                for (Transaction t : history) {
                    out.println("TX," + t.serialize());
                }
                System.out.println("Saved portfolio to " + filename);
            } catch (IOException e) {
                System.out.println("Error saving file: " + e.getMessage());
            }
        }

        void loadFromFile(String filename) {
            File file = new File(filename);
            if (!file.exists()) return;
            holdings.clear();
            history.clear();
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.startsWith("CASH,")) {
                        cashBalance = Double.parseDouble(line.substring(5));
                    } else if (line.startsWith("HOLDING,")) {
                        String[] p = line.split(",");
                        if (p.length == 3) holdings.put(p[1], Integer.parseInt(p[2]));
                    } else if (line.startsWith("TX,")) {
                        Transaction t = Transaction.deserialize(line.substring(3));
                        if (t != null) history.add(t);
                    }
                }
            } catch (IOException | NumberFormatException e) {
                System.out.println("Could not load saved portfolio: " + e.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        final double INITIAL_CAPITAL = 100000.0;
        final String SAVE_FILE = "portfolio_data.txt";

        Map<String, Stock> market = new LinkedHashMap<>();
        market.put("TCS", new Stock("TCS", "Tata Consultancy Services", 3850.0));
        market.put("INFY", new Stock("INFY", "Infosys Ltd", 1520.0));
        market.put("RELI", new Stock("RELI", "Reliance Industries", 2940.0));
        market.put("HDFC", new Stock("HDFC", "HDFC Bank", 1680.0));

        Portfolio portfolio = new Portfolio(INITIAL_CAPITAL);
        portfolio.loadFromFile(SAVE_FILE);

        Scanner sc = new Scanner(System.in);
        Random random = new Random();

        while (true) {
            System.out.println("\n=== CodeAlpha: Stock Trading Platform ===");
            System.out.println("1. View Market Data");
            System.out.println("2. Buy Stock");
            System.out.println("3. Sell Stock");
            System.out.println("4. View Portfolio Report");
            System.out.println("5. View Transaction History");
            System.out.println("6. Simulate Market Price Tick");
            System.out.println("7. Save & Exit");
            System.out.print("Choose option: ");

            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1":
                    printMarket(market);
                    break;
                case "2":
                    printMarket(market);
                    System.out.print("Enter symbol to BUY: ");
                    String bSym = sc.nextLine().trim().toUpperCase();
                    if (!market.containsKey(bSym)) {
                        System.out.println("Unknown stock symbol.");
                        break;
                    }
                    int bQty = readInt(sc, "Enter quantity: ");
                    portfolio.buy(market.get(bSym), bQty);
                    break;
                case "3":
                    printMarket(market);
                    System.out.print("Enter symbol to SELL: ");
                    String sSym = sc.nextLine().trim().toUpperCase();
                    if (!market.containsKey(sSym)) {
                        System.out.println("Unknown stock symbol.");
                        break;
                    }
                    int sQty = readInt(sc, "Enter quantity: ");
                    portfolio.sell(market.get(sSym), sQty);
                    break;
                case "4":
                    portfolio.printReport(market, INITIAL_CAPITAL);
                    break;
                case "5":
                    portfolio.printHistory();
                    break;
                case "6":
                    simulateTick(market, random);
                    printMarket(market);
                    break;
                case "7":
                    portfolio.saveToFile(SAVE_FILE);
                    System.out.println("Goodbye!");
                    sc.close();
                    return;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    private static void printMarket(Map<String, Stock> market) {
        System.out.println("\n--- Market Data ---");
        System.out.printf("%-8s %-28s %-10s%n", "Symbol", "Company", "Price");
        for (Stock s : market.values()) {
            System.out.printf("%-8s %-28s %-10.2f%n", s.symbol, s.name, s.price);
        }
    }

    private static void simulateTick(Map<String, Stock> market, Random random) {
        for (Stock s : market.values()) {
            double changePct = (random.nextDouble() * 6.0) - 3.0; // -3% to +3%
            s.price = Math.max(10.0, s.price * (1.0 + changePct / 100.0));
        }
        System.out.println("Market prices updated!");
    }

    private static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }
}
