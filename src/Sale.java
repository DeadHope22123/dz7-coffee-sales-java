public class Sale {
    private final String id;
    private final String date;
    private final String drink;
    private final int volumeMl;
    private final double price;
    private final String barista;
    private final String payment;
    private final String note;

    public Sale(String id, String date, String drink, int volumeMl, double price, String barista, String payment, String note) {
        this.id = id;
        this.date = date;
        this.drink = drink;
        this.volumeMl = volumeMl;
        this.price = price;
        this.barista = barista;
        this.payment = payment;
        this.note = note;
    }

    public String getId() {
        return id;
    }

    public String getDate() {
        return date;
    }

    public String getDrink() {
        return drink;
    }

    public int getVolumeMl() {
        return volumeMl;
    }

    public double getPrice() {
        return price;
    }

    public String getBarista() {
        return barista;
    }

    public String getPayment() {
        return payment;
    }

    public String getNote() {
        return note;
    }

    public boolean hasEmptyPayment() {
        return payment == null || payment.trim().isEmpty();
    }

    public boolean hasZeroPrice() {
        return price == 0.0;
    }

    public boolean isValid() {
        return !hasEmptyPayment() && !hasZeroPrice();
    }
}
