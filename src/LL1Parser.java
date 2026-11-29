
import java.util.*;

public class LL1Parser {

    static Map<String, List<List<String>>> grammar =
            new LinkedHashMap<>();

    static Map<String, Set<String>> first =
            new LinkedHashMap<>();

    static Map<String, Set<String>> follow =
            new LinkedHashMap<>();

    static Map<String, Map<String, List<String>>> table =
            new LinkedHashMap<>();

    static Set<String> terminals = new LinkedHashSet<>();

    static String startSymbol = "E";
    static String EPSILON = "ε";

    // Initialize Grammar
    static void initializeGrammar() {

        addProduction("E", "T Q");
        addProduction("Q", "+ T Q");
        addProduction("Q", "ε");
        addProduction("T", "F R");
        addProduction("R", "* F R");
        addProduction("R", "ε");
        addProduction("F", "( E )");
        addProduction("F", "id");

        terminals.addAll(Arrays.asList(
                "id", "+", "*", "(", ")"
        ));

        for (String nt : grammar.keySet()) {
            first.put(nt, new LinkedHashSet<>());
            follow.put(nt, new LinkedHashSet<>());
            table.put(nt, new LinkedHashMap<>());
        }
    }

    static void addProduction(String lhs, String rhs) {

        grammar.putIfAbsent(lhs, new ArrayList<>());

        grammar.get(lhs).add(
                Arrays.asList(rhs.split(" "))
        );
    }

    // Find FIRST of a sequence
    static Set<String> firstOfSequence(List<String> sequence) {

        Set<String> result = new LinkedHashSet<>();

        if (sequence.size() == 1 &&
                sequence.get(0).equals(EPSILON)) {
            result.add(EPSILON);
            return result;
        }

        boolean allNullable = true;

        for (String symbol : sequence) {

            if (symbol.equals(EPSILON)) {
                result.add(EPSILON);
                break;
            }

            if (terminals.contains(symbol)) {
                result.add(symbol);
                allNullable = false;
                break;
            }

            Set<String> symbolFirst = first.get(symbol);

            if (symbolFirst == null) {
                allNullable = false;
                break;
            }

            for (String item : symbolFirst) {
                if (!item.equals(EPSILON)) {
                    result.add(item);
                }
            }

            if (!symbolFirst.contains(EPSILON)) {
                allNullable = false;
                break;
            }
        }

        if (allNullable) {
            result.add(EPSILON);
        }

        return result;
    }

    // Calculate FIRST sets
    static void calculateFirst() {

        boolean changed;

        do {
            changed = false;

            for (String nt : grammar.keySet()) {

                for (List<String> production : grammar.get(nt)) {

                    Set<String> result =
                            firstOfSequence(production);

                    if (first.get(nt).addAll(result)) {
                        changed = true;
                    }
                }
            }

        } while (changed);
    }

    // Calculate FOLLOW sets
    static void calculateFollow() {

        follow.get(startSymbol).add("$");

        boolean changed;

        do {
            changed = false;

            for (String nt : grammar.keySet()) {

                for (List<String> production : grammar.get(nt)) {

                    for (int i = 0; i < production.size(); i++) {

                        String symbol = production.get(i);

                        if (!grammar.containsKey(symbol)) {
                            continue;
                        }

                        List<String> remaining =
                                production.subList(i + 1,
                                        production.size());

                        Set<String> nextFirst =
                                firstOfSequence(remaining);

                        for (String item : nextFirst) {
                            if (!item.equals(EPSILON)) {
                                if (follow.get(symbol).add(item)) {
                                    changed = true;
                                }
                            }
                        }

                        if (nextFirst.contains(EPSILON)) {
                            if (follow.get(symbol).addAll(
                                    follow.get(nt))) {
                                changed = true;
                            }
                        }
                    }
                }
            }

        } while (changed);
    }

    // Construct Predictive Parsing Table
    static void constructTable() {

        for (String nt : grammar.keySet()) {

            for (List<String> production : grammar.get(nt)) {

                Set<String> firstSet =
                        firstOfSequence(production);

                for (String terminal : firstSet) {

                    if (!terminal.equals(EPSILON)) {
                        table.get(nt).put(terminal, production);
                    }
                }

                if (firstSet.contains(EPSILON)) {

                    for (String terminal : follow.get(nt)) {
                        table.get(nt).put(terminal, production);
                    }
                }
            }
        }
    }

    // Display FIRST sets
    static void displayFirst() {

        System.out.println("\nFIRST SETS:");

        for (String nt : grammar.keySet()) {
            System.out.println(nt + " = " + first.get(nt));
        }
    }

    // Display FOLLOW sets
    static void displayFollow() {

        System.out.println("\nFOLLOW SETS:");

        for (String nt : grammar.keySet()) {
            System.out.println(nt + " = " + follow.get(nt));
        }
    }

    // Display Parsing Table
    static void displayTable() {

        System.out.println("\nPREDICTIVE PARSING TABLE:");

        System.out.printf("%-12s", "NON-TERM");

        for (String t : Arrays.asList(
                "id", "+", "*", "(", ")", "$")) {
            System.out.printf("%-18s", t);
        }

        System.out.println();

        for (String nt : grammar.keySet()) {

            System.out.printf("%-12s", nt);

            for (String t : Arrays.asList(
                    "id", "+", "*", "(", ")", "$")) {

                List<String> production =
                        table.get(nt).get(t);

                String value = "-";

                if (production != null) {
                    value = nt + " -> " +
                            String.join(" ", production);
                }

                System.out.printf("%-18s", value);
            }

            System.out.println();
        }
    }

    // Perform LL(1) Parsing
    static void parse(String input) {

        List<String> tokens = new ArrayList<>(
                Arrays.asList(input.trim().split("\\s+"))
        );

        tokens.add("$");

        Stack<String> stack = new Stack<>();

        stack.push("$");
        stack.push(startSymbol);

        int index = 0;

        System.out.println("\nPARSING PROCESS:");
        System.out.printf("%-30s %-25s %-25s%n",
                "STACK", "INPUT", "ACTION");

        while (!stack.isEmpty()) {

            String top = stack.peek();
            String current = tokens.get(index);

            String stackDisplay =
                    String.join(" ", stack);

            String remainingInput =
                    String.join(" ",
                            tokens.subList(index, tokens.size()));

            // Both are $
            if (top.equals("$") &&
                    current.equals("$")) {

                System.out.printf("%-30s %-25s %-25s%n",
                        stackDisplay, remainingInput, "ACCEPT");

                System.out.println("\nSTRING ACCEPTED!");
                return;
            }

            // Terminal matching
            if (!grammar.containsKey(top)) {

                if (top.equals(current)) {

                    stack.pop();
                    index++;

                    System.out.printf("%-30s %-25s %-25s%n",
                            stackDisplay, remainingInput,
                            "Match " + current);

                } else {

                    System.out.println("\nSTRING REJECTED!");
                    return;
                }
            }

            // Non-terminal expansion
            else {

                List<String> production =
                        table.get(top).get(current);

                if (production == null) {

                    System.out.println("\nSTRING REJECTED!");
                    return;
                }

                stack.pop();

                if (!(production.size() == 1 &&
                        production.get(0).equals(EPSILON))) {

                    for (int i = production.size() - 1;
                         i >= 0; i--) {
                        stack.push(production.get(i));
                    }
                }

                System.out.printf("%-30s %-25s %-25s%n",
                        stackDisplay, remainingInput,
                        top + " -> " +
                                String.join(" ", production));
            }
        }

        System.out.println("\nSTRING REJECTED!");
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        initializeGrammar();

        calculateFirst();
        calculateFollow();
        constructTable();

        System.out.println("LL(1) PARSER");

        displayFirst();
        displayFollow();
        displayTable();

        System.out.println(
                "\nEnter expression tokens separated by spaces:"
        );

        System.out.println(
                "Example: id + id * id"
        );

        String input = sc.nextLine();

        parse(input);

        sc.close();
    }
}
