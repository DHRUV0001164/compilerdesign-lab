
import java.util.*;

public class PredictiveLL1Parser {

    static Map<String, Map<String, String>> table =
            new LinkedHashMap<>();

    static void initializeTable() {

        String[] nonTerminals = {"E", "Q", "T", "R", "F"};

        for (String nt : nonTerminals) {
            table.put(nt, new LinkedHashMap<>());
        }

        table.get("E").put("i", "TQ");
        table.get("E").put("(", "TQ");

        table.get("Q").put("+", "+TQ");
        table.get("Q").put(")", "ε");
        table.get("Q").put("$", "ε");

        table.get("T").put("i", "FR");
        table.get("T").put("(", "FR");

        table.get("R").put("*", "*FR");
        table.get("R").put("+", "ε");
        table.get("R").put(")", "ε");
        table.get("R").put("$", "ε");

        table.get("F").put("i", "i");
        table.get("F").put("(", "(E)");
    }

    static boolean isNonTerminal(String symbol) {
        return table.containsKey(symbol);
    }

    static boolean parse(String input) {

        input += "$";

        Stack<String> stack = new Stack<>();
        stack.push("$");
        stack.push("E");

        int pointer = 0;

        System.out.printf("%-20s %-20s %-20s%n",
                "STACK", "INPUT", "ACTION");

        while (!stack.isEmpty()) {

            String top = stack.peek();
            String current = String.valueOf(input.charAt(pointer));

            if (top.equals("$") && current.equals("$")) {
                System.out.println("Input accepted.");
                return true;
            }

            if (!isNonTerminal(top)) {

                if (top.equals(current)) {

                    System.out.printf("%-20s %-20s %-20s%n",
                            stack, input.substring(pointer),
                            "MATCH " + top);

                    stack.pop();
                    pointer++;

                } else {
                    System.out.println("Terminal mismatch!");
                    return false;
                }

            } else {

                String production = table.get(top).get(current);

                if (production == null) {
                    System.out.println("No production found!");
                    return false;
                }

                System.out.printf("%-20s %-20s %-20s%n",
                        stack, input.substring(pointer),
                        top + " -> " + production);

                stack.pop();

                if (!production.equals("ε")) {
                    for (int i = production.length() - 1; i >= 0; i--) {
                        stack.push(String.valueOf(production.charAt(i)));
                    }
                }
            }
        }

        return false;
    }

    public static void main(String[] args) {

        initializeTable();

        Scanner sc = new Scanner(System.in);

        System.out.print("Enter input string (use i for identifier): ");
        String input = sc.nextLine().replaceAll("\\s+", "");

        if (!input.matches("[i+*()]+")) {
            System.out.println("Invalid input symbols!");
            return;
        }

        if (parse(input)) {
            System.out.println("STRING ACCEPTED");
        } else {
            System.out.println("STRING REJECTED");
        }

        sc.close();
    }
}
