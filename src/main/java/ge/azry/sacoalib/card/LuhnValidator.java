package ge.azry.sacoalib.card;

public class LuhnValidator {
  public static boolean isValid(String number) {
    if (number == null || number.isEmpty()) {
      return false;
    }

    int sum = 0;
    boolean alternate = false;

    for (int i = number.length() - 1; i >= 0; i--) {
      char c = number.charAt(i);
      if (!Character.isDigit(c)) {
        return false;
      }

      int n = Character.getNumericValue(c);

      if (alternate) {
        n *= 2;
        if (n > 9) {
          n -= 9;
        }
      }

      sum += n;
      alternate = !alternate;
    }

    return sum % 10 == 0;
  }
}
