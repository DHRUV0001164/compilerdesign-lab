
import java.util.*;

public class LR0Parser {

    // Production representation
    static class Production {
        String lhs;
        String rhs;

        Production(String lhs, String rhs) {
            this.lhs = lhs;
            this.rhs = rhs;
        }

        public String toString() {
            return lhs + " -> " + rhs;
        }
    }

    // LR(0) Item representation
    static class Item {
        int production;
        int dot;

        Item(int production, int dot) {
            this.production = production;
            this.dot = dot;
        }

        public boolean equals(Object obj) {
            if (!(obj instanceof Item)) return false;

            Item other = (Item) obj;

            return production == other.production
                    && dot == other.dot;
        }

        public int hashCode() {
            return Objects.hash(production, dot);
        }
    }

    static List<Production> productions = new ArrayList<>();

    static List<Set<Item>> states = new ArrayList<>();

    static Map<String, Integer> transitions = new LinkedHashMap<>();

    static Map<Integer, Map<String, String>> action =
            new LinkedHashMap<>();

    static Map<Integer, Map<String, Integer>> goTo =
            new LinkedHashMap<>();

    static Set<String> terminals =
            new LinkedHashSet<>(Arrays.asList("a", "b", "$"));

    static Set<String> nonTerminals =
            new LinkedHashSet<>(Arrays.asList("S"));

    static void initializeGrammar() {

        // Augmented production
        productions.add(new Production("S'", "S"));

        // Original grammar
        productions.add(new Production("S", "aS"));
        productions.add(new Production("S", "b"));
    }

    // Get symbol after dot
    static String symbolAfterDot(Item item) {

        String rhs = productions.get(item.production).rhs;

        if (item.dot >= rhs.length()) {
            return null;
        }

        return String.valueOf(rhs.charAt(item.dot));
    }

    // Calculate Closure
    static Set<Item> closure(Set<Item> items) {

        Set<Item> result = new LinkedHashSet<>(items);

        boolean changed;

        do {
            changed = false;

            List<Item> currentItems =
                    new ArrayList<>(result);

            for (Item item : currentItems) {

                String symbol = symbolAfterDot(item);

                if (symbol != null &&
                        nonTerminals.contains(symbol)) {

                    for (int i = 1; i < productions.size(); i++) {

                        if (productions.get(i).lhs.equals(symbol)) {

                            Item newItem = new Item(i, 0);

                            if (result.add(newItem)) {
                                changed = true;
                            }
                        }
                    }
                }
            }

        } while (changed);

        return result;
    }

    // Calculate GOTO
    static Set<Item> gotoState(Set<Item> items,
                               String symbol) {

        Set<Item> movedItems = new LinkedHashSet<>();

        for (Item item : items) {

            String next = symbolAfterDot(item);

            if (symbol.equals(next)) {

                movedItems.add(
                        new Item(item.production, item.dot + 1)
                );
            }
        }

        if (movedItems.isEmpty()) {
            return movedItems;
        }

        return closure(movedItems);
    }

    // Generate Canonical Collection
    static void generateStates() {

        Set<Item> initial = new LinkedHashSet<>();

        initial.add(new Item(0, 0));

        states.add(closure(initial));

        for (int i = 0; i < states.size(); i++) {

            Set<String> symbols = new LinkedHashSet<>();

            for (Item item : states.get(i)) {

                String symbol = symbolAfterDot(item);

                if (symbol != null) {
                    symbols.add(symbol);
                }
            }

            for (String symbol : symbols) {

                Set<Item> nextState =
                        gotoState(states.get(i), symbol);

                if (nextState.isEmpty()) continue;

                int stateNumber = -1;

                for (int j = 0; j < states.size(); j++) {

                    if (states.get(j).equals(nextState)) {
                        stateNumber = j;
                        break;
                    }
                }

                if (stateNumber == -1) {

                    states.add(nextState);
                    stateNumber = states.size() - 1;
                }

                transitions.put(
                        i + "|" + symbol, stateNumber
                );
            }
        }
    }

    // Display LR(0) Item Sets
    static void displayStates() {

        System.out.println("\nCANONICAL COLLECTION:");

        for (int i = 0; i < states.size(); i++) {

            System.out.println("\nI" + i + ":");

            for (Item item : states.get(i)) {

                Production p =
                        productions.get(item.production);

                String rhs = p.rhs;

                String dotted = rhs.substring(0, item.dot)
                        + "." + rhs.substring(item.dot);

                System.out.println(
                        p.lhs + " -> " + dotted
                );
            }
        }
    }

    static boolean addAction(int state,
                             String symbol,
                             String value) {

        Map<String, String> row = action.get(state);

        String existing = row.get(symbol);

        if (existing != null && !existing.equals(value)) {

            System.out.println(
                    "CONFLICT at state " + state
                            + ", symbol " + symbol
            );

            return false;
        }

        row.put(symbol, value);
        return true;
    }

    // Construct ACTION and GOTO Tables
    static boolean constructTables() {

        for (int i = 0; i < states.size(); i++) {

            action.put(i, new LinkedHashMap<>());
            goTo.put(i, new LinkedHashMap<>());
        }

        boolean valid = true;

        for (int i = 0; i < states.size(); i++) {

            for (String symbol : terminals) {

                Integer next = transitions.get(
                        i + "|" + symbol
                );

                if (next != null && !symbol.equals("$")) {

                    valid &= addAction(
                            i, symbol, "S" + next
                    );
                }
            }

            for (String nt : nonTerminals) {

                Integer next = transitions.get(
                        i + "|" + nt
                );

                if (next != null) {
                    goTo.get(i).put(nt, next);
                }
            }

            for (Item item : states.get(i)) {

                Production p =
                        productions.get(item.production);

                if (item.dot == p.rhs.length()) {

                    // Accept
                    if (item.production == 0) {

                        valid &= addAction(
                                i, "$", "ACC"
                        );
                    }

                    // Reduce
                    else {

                        for (String terminal : terminals) {

                            valid &= addAction(
                                    i, terminal,
                                    "R" + item.production
                            );
                        }
                    }
                }
            }
        }

        return valid;
    }

    // Display Parsing Table
    static void displayTable() {

        System.out.println("\nLR(0) PARSING TABLE:");

        System.out.printf("%-10s %-10s %-10s %-10s %-10s%n",
                "STATE", "a", "b", "S", " ");

        for (int i = 0; i < states.size(); i++) {

            System.out.printf("%-10d", i);

            for (String symbol :
                    Arrays.asList("a", "b")) {

                String value = action.get(i)
                        .getOrDefault(symbol, "-");

                System.out.printf("%-10s", value);
            }

            String gotoValue = goTo.get(i)
                    .containsKey("S")
                    ? goTo.get(i).get("S").toString()
                    : "-";

            System.out.printf("%-10s%n", gotoValue);
        }
    }

    // Perform LR(0) Parsing
    static void parse(String input) {

        Stack<Integer> stack = new Stack<>();

        stack.push(0);

        input += "$";

        int index = 0;

        System.out.println("\nPARSING PROCESS:");

        System.out.printf("%-20s %-15s %-20s%n",
                "STACK", "INPUT", "ACTION");

        while (index < input.length()) {

            int state = stack.peek();

            String symbol =
                    String.valueOf(input.charAt(index));

            String currentAction = action.get(state)
                    .get(symbol);

            String remaining = input.substring(index);

            if (currentAction == null) {

                System.out.println("\nSTRING REJECTED!");
                return;
            }

            if (currentAction.equals("ACC")) {

                System.out.println("STRING ACCEPTED!");
                return;
            }

            if (currentAction.startsWith("S")) {

                int nextState = Integer.parseInt(
                        currentAction.substring(1)
                );

                stack.push(nextState);

                index++;

            } else if (currentAction.startsWith("R")) {

                int productionNumber = Integer.parseInt(
                        currentAction.substring(1)
                );

                Production p =
                        productions.get(productionNumber);

                for (int j = 0; j < p.rhs.length(); j++) {

                    if (stack.size() <= 1) {
                        System.out.println("\nSTRING REJECTED!");
                        return;
                    }

                    stack.pop();
                }

                int top = stack.peek();

                Integer nextState = goTo.get(top)
                        .get(p.lhs);

                if (nextState == null) {

                    System.out.println("\nSTRING REJECTED!");
                    return;
                }

                stack.push(nextState);

            } else {

                System.out.println("\nSTRING REJECTED!");
                return;
            }

            System.out.printf("%-20s %-15s %-20s%n",
                    stack, remaining, currentAction);
        }

        System.out.println("\nSTRING REJECTED!");
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        initializeGrammar();

        generateStates();

        displayStates();

        boolean valid = constructTables();

        displayTable();

        if (!valid) {

            System.out.println(
                    "\nGrammar is NOT LR(0) due to conflicts."
            );

        } else {

            System.out.println(
                    "\nGrammar is LR(0)."
            );

            System.out.print(
                    "\nEnter input string (example: aaab): "
            );

            String input = sc.nextLine().trim();

            parse(input);
        }

        sc.close();
    }
}