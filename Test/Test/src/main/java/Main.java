import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        LocalDate localDate = LocalDate.now().minusMonths(11);
        String month = localDate.getYear() + "" + String.format("%02d", localDate.getMonthValue());
        System.out.println(month);
    }
}
