
import java.util.Scanner;

public class BacktrackingParser {

    static String input;
    static int position;

    // S -> aA | aB
    static boolean S() {

        int savedPosition = position;

        // Try S -> aA
        if (match('a') && A()) {
            return true;
        }

        // Backtrack
        position = savedPosition;

        // Try S -> aB
        if (match('a') && B()) {
            return true;
        }

        // Backtrack if both alternatives fail
        position = savedPosition;
        return false;
    }

    // A -> b
    static boolean A() {
        return match('b');
    }

    // B -> c
    static boolean B() {
        return match('c');
    }

    // Match the current input character
    static boolean match(char expected) {

        if (position < input.length()
                && input.charAt(position) == expected) {

            position++;
            return true;
        }

        return false;
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.print("Enter input string: ");
        input = sc.nextLine().replaceAll("\\s+", "");

        position = 0;

        if (S() && position == input.length()) {
            System.out.println("STRING ACCEPTED");
        } else {
            System.out.println("STRING REJECTED");
        }

        sc.close();
    }
}
