import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Main {
    private static final Charset WIN_1251 = Charset.forName("Windows-1251");

    public static void main(String[] args) {
        Path septemberFile = Paths.get("data", "sales_september.csv");
        Path octoberFile = Paths.get("data", "sales_october.csv");
        Path reportFile = Paths.get("report.txt");

        try {
            List<Sale> allSales = new ArrayList<>();
            allSales.addAll(readWithBufferedReader(septemberFile, StandardCharsets.UTF_8));
            allSales.addAll(readWithBufferedReader(octoberFile, WIN_1251));

            int totalRows = allSales.size();
            int emptyPaymentCount = 0;
            int zeroPriceCount = 0;

            Map<String, Double> revenueByDrink = new HashMap<>();
            Map<String, Double> revenueByDate = new HashMap<>();

            for (Sale sale : allSales) {
                if (sale.hasEmptyPayment()) {
                    emptyPaymentCount++;
                }
                if (sale.hasZeroPrice()) {
                    zeroPriceCount++;
                }
                if (sale.isValid()) {
                    revenueByDrink.merge(sale.getDrink(), sale.getPrice(), Double::sum);
                    revenueByDate.merge(sale.getDate(), sale.getPrice(), Double::sum);
                }
            }

            String topDrink = "";
            double topDrinkRevenue = 0.0;
            for (Map.Entry<String, Double> entry : revenueByDrink.entrySet()) {
                if (entry.getValue() > topDrinkRevenue) {
                    topDrinkRevenue = entry.getValue();
                    topDrink = entry.getKey();
                }
            }

            String topDate = "";
            double topDateRevenue = 0.0;
            for (Map.Entry<String, Double> entry : revenueByDate.entrySet()) {
                if (entry.getValue() > topDateRevenue) {
                    topDateRevenue = entry.getValue();
                    topDate = entry.getKey();
                }
            }

            String topOctoberBarista = findTopBaristaInOctober(octoberFile);
            int septemberCardOrders = countSeptemberCardOrders(septemberFile);

            List<String> answers = List.of(
                    String.valueOf(totalRows),
                    String.valueOf(emptyPaymentCount),
                    String.valueOf(zeroPriceCount),
                    topDrink,
                    String.valueOf(Math.round(topDrinkRevenue)),
                    topOctoberBarista,
                    String.valueOf(septemberCardOrders),
                    topDate
            );

            writeReport(reportFile, answers);

            for (int i = 0; i < answers.size(); i++) {
                System.out.println((i + 1) + ". " + answers.get(i));
            }
        } catch (IOException e) {
            System.err.println("Ошибка при работе с файлами: " + e.getMessage());
        }
    }

    private static List<Sale> readWithBufferedReader(Path path, Charset charset) throws IOException {
        List<Sale> sales = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, charset)) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                Sale sale = parseSale(line);
                if (sale != null) {
                    sales.add(sale);
                }
            }
        }
        return sales;
    }

    private static int countSeptemberCardOrders(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        int count = 0;
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.trim().isEmpty()) {
                continue;
            }
            Sale sale = parseSale(line);
            if (sale != null && "карта".equalsIgnoreCase(sale.getPayment().trim())) {
                count++;
            }
        }
        return count;
    }

    private static String findTopBaristaInOctober(Path path) throws IOException {
        try (Stream<String> lines = Files.lines(path, WIN_1251)) {
            Map<String, Long> counts = lines
                    .skip(1)
                    .filter(line -> !line.trim().isEmpty())
                    .map(Main::parseSale)
                    .filter(sale -> sale != null && sale.isValid())
                    .collect(Collectors.groupingBy(Sale::getBarista, Collectors.counting()));

            return counts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("");
        }
    }

    private static Sale parseSale(String line) {
        List<String> fields = parseCsvLine(line);
        if (fields.size() < 7) {
            return null;
        }
        String id = fields.get(0).trim();
        String date = fields.get(1).trim();
        String drink = fields.get(2).trim();
        int volumeMl = parseIntSafe(fields.get(3).trim());
        double price = parseDoubleSafe(fields.get(4).trim());
        String barista = fields.get(5).trim();
        String payment = fields.get(6).trim();
        String note = fields.size() > 7 ? fields.get(7).trim() : "";

        return new Sale(id, date, drink, volumeMl, price, barista, payment, note);
    }

    private static List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result;
    }

    private static int parseIntSafe(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static double parseDoubleSafe(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static void writeReport(Path reportFile, List<String> answers) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(reportFile, StandardCharsets.UTF_8)) {
            for (String answer : answers) {
                writer.write(answer);
                writer.newLine();
            }
        }
    }
}
