
import java.util.Scanner;

public class RecursiveDescent {

    static String input;
    static int position = 0;

    static char currentChar() {
        if (position < input.length()) {
            return input.charAt(position);
        }
        return '\0';
    }

    // E -> T E'
    static boolean E() {
        return T() && EPrime();
    }

    // E' -> + T E' | epsilon
    static boolean EPrime() {
        if (currentChar() == '+') {
            position++;

            if (T()) {
                return EPrime();
            }

            return false;
        }

        return true;
    }

    // T -> F T'
    static boolean T() {
        return F() && TPrime();
    }

    // T' -> * F T' | epsilon
    static boolean TPrime() {
        if (currentChar() == '*') {
            position++;

            if (F()) {
                return TPrime();
            }

            return false;
        }

        return true;
    }

    // F -> (E) | i
    static boolean F() {

        if (currentChar() == 'i') {
            position++;
            return true;
        }

        if (currentChar() == '(') {
            position++;

            if (E() && currentChar() == ')') {
                position++;
                return true;
            }

            return false;
        }

        return false;
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.print("Enter an expression: ");
        input = sc.nextLine().replaceAll("\\s+", "");

        position = 0;

        if (E() && position == input.length()) {
            System.out.println("STRING ACCEPTED");
        } else {
            System.out.println("STRING REJECTED");
        }

        sc.close();
    }
}
