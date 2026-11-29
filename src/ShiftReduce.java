
import java.util.*;

public class ShiftReduce {

    static class Production {
        String lhs;
        String rhs;

        Production(String lhs, String rhs) {
            this.lhs = lhs;
            this.rhs = rhs;
        }
    }

    static ArrayList<Production> productions = new ArrayList<>();

    static void initializeGrammar() {
        productions.add(new Production("E", "E+T"));
        productions.add(new Production("E", "T"));
        productions.add(new Production("T", "T*F"));
        productions.add(new Production("T", "F"));
        productions.add(new Production("F", "(E)"));
        productions.add(new Production("F", "i"));
    }

    static String reduce(String stack) {

        // Try longer productions first.
        for (Production p : productions) {

            if (stack.endsWith(p.rhs)) {

                int start = stack.length() - p.rhs.length();

                return stack.substring(0, start) + p.lhs;
            }
        }

        return null;
    }

    static boolean parse(String input) {

        input = input.replaceAll("\\s+", "");

        if (input.isEmpty() || !input.matches("[i+*()]+")) {
            return false;
        }

        input += "$";

        StringBuilder stack = new StringBuilder("$");
        int pointer = 0;

        System.out.printf("%-20s %-20s %-20s%n",
                "STACK", "INPUT", "ACTION");

        while (true) {

            String remaining = input.substring(pointer);

            // Accept condition
            if (stack.toString().equals("$E")
                    && remaining.equals("$")) {

                System.out.printf("%-20s %-20s %-20s%n",
                        stack, remaining, "ACCEPT");

                return true;
            }

            // Try reduction first
            String reducedStack = reduce(stack.toString());

            if (reducedStack != null) {

                System.out.printf("%-20s %-20s %-20s%n",
                        stack, remaining, "REDUCE");

                stack = new StringBuilder(reducedStack);

            } else if (pointer < input.length() - 1) {

                // Shift next input symbol
                System.out.printf("%-20s %-20s %-20s%n",
                        stack, remaining, "SHIFT");

                stack.append(input.charAt(pointer));
                pointer++;

            } else {

                System.out.printf("%-20s %-20s %-20s%n",
                        stack, remaining, "ERROR");

                return false;
            }
        }
    }

    public static void main(String[] args) {

        initializeGrammar();

        Scanner sc = new Scanner(System.in);

        System.out.print("Enter input string (use i for identifier): ");
        String input = sc.nextLine();

        if (parse(input)) {
            System.out.println("\nSTRING ACCEPTED");
        } else {
            System.out.println("\nSTRING REJECTED");
        }

        sc.close();
    }
}
