
import java.util.*;

public class CLRParser {

    // Production class
    static class Production {
        String lhs, rhs;

        Production(String lhs, String rhs) {
            this.lhs = lhs;
            this.rhs = rhs;
        }
    }

    // LR(1) Item class
    static class Item {
        int production;
        int dot;
        char lookahead;

        Item(int production, int dot, char lookahead) {
            this.production = production;
            this.dot = dot;
            this.lookahead = lookahead;
        }

        public boolean equals(Object obj) {
            if (!(obj instanceof Item)) return false;

            Item other = (Item) obj;

            return production == other.production
                    && dot == other.dot
                    && lookahead == other.lookahead;
        }

        public int hashCode() {
            return Objects.hash(production, dot, lookahead);
        }
    }

    static List<Production> productions = new ArrayList<>();

    static List<Set<Item>> states = new ArrayList<>();

    static Set<Character> terminals = new LinkedHashSet<>();
    static Set<Character> nonTerminals = new LinkedHashSet<>();

    static Map<Character, Set<Character>> first =
            new LinkedHashMap<>();

    static Map<String, Integer> transitions =
            new LinkedHashMap<>();

    static Map<Integer, Map<Character, String>> action =
            new LinkedHashMap<>();

    static Map<Integer, Map<Character, Integer>> goTo =
            new LinkedHashMap<>();

    static char startSymbol = 'S';

    // Initialize Grammar
    static void initializeGrammar() {

        productions.add(new Production("Z", "S"));
        productions.add(new Production("S", "CC"));
        productions.add(new Production("C", "cC"));
        productions.add(new Production("C", "d"));

        for (Production p : productions) {
            nonTerminals.add(p.lhs.charAt(0));
        }

        for (Production p : productions) {
            for (char ch : p.rhs.toCharArray()) {

                if (!nonTerminals.contains(ch)) {
                    terminals.add(ch);
                }
            }
        }

        terminals.add('$');

        for (char nt : nonTerminals) {
            first.put(nt, new LinkedHashSet<>());
        }
    }

    // Calculate FIRST Sets
    static void calculateFirst() {

        boolean changed;

        do {
            changed = false;

            for (Production p : productions) {

                char lhs = p.lhs.charAt(0);
                char symbol = p.rhs.charAt(0);

                if (terminals.contains(symbol)) {

                    if (first.get(lhs).add(symbol)) {
                        changed = true;
                    }

                } else {

                    if (first.get(lhs).addAll(
                            first.get(symbol))) {
                        changed = true;
                    }
                }
            }

        } while (changed);
    }

    // FIRST of beta followed by lookahead
    static Set<Character> firstOfSequence(
            String sequence, char lookahead) {

        Set<Character> result = new LinkedHashSet<>();

        if (sequence.isEmpty()) {
            result.add(lookahead);
            return result;
        }

        for (char symbol : sequence.toCharArray()) {

            if (terminals.contains(symbol)) {

                result.add(symbol);
                return result;
            }

            result.addAll(first.get(symbol));

            // This grammar has no epsilon productions.
            // Therefore, no nullable-symbol continuation is needed.
            return result;
        }

        result.add(lookahead);

        return result;
    }

    // Get symbol after dot
    static Character symbolAfterDot(Item item) {

        String rhs = productions.get(item.production).rhs;

        if (item.dot >= rhs.length()) {
            return null;
        }

        return rhs.charAt(item.dot);
    }

    // Calculate CLR Closure
    static Set<Item> closure(Set<Item> items) {

        Set<Item> result = new LinkedHashSet<>(items);

        boolean changed;

        do {
            changed = false;

            List<Item> current = new ArrayList<>(result);

            for (Item item : current) {

                Character symbol = symbolAfterDot(item);

                if (symbol == null ||
                        !nonTerminals.contains(symbol)) {
                    continue;
                }

                Production p = productions.get(item.production);

                String beta = p.rhs.substring(item.dot + 1);

                Set<Character> lookaheads =
                        firstOfSequence(beta, item.lookahead);

                for (int i = 1; i < productions.size(); i++) {

                    Production next = productions.get(i);

                    if (next.lhs.charAt(0) == symbol) {

                        for (char la : lookaheads) {

                            Item newItem = new Item(i, 0, la);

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
    static Set<Item> gotoState(
            Set<Item> items, char symbol) {

        Set<Item> moved = new LinkedHashSet<>();

        for (Item item : items) {

            Character next = symbolAfterDot(item);

            if (next != null && next == symbol) {

                moved.add(
                        new Item(
                                item.production,
                                item.dot + 1,
                                item.lookahead
                        )
                );
            }
        }

        if (moved.isEmpty()) {
            return moved;
        }

        return closure(moved);
    }

    // Generate Canonical LR(1) Collection
    static void generateStates() {

        Set<Item> initial = new LinkedHashSet<>();

        // Initial item: [Z -> .S, $]
        initial.add(new Item(0, 0, '$'));

        states.add(closure(initial));

        for (int i = 0; i < states.size(); i++) {

            Set<Character> symbols = new LinkedHashSet<>();

            for (Item item : states.get(i)) {

                Character symbol = symbolAfterDot(item);

                if (symbol != null) {
                    symbols.add(symbol);
                }
            }

            for (char symbol : symbols) {

                Set<Item> nextState =
                        gotoState(states.get(i), symbol);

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

    // Display Canonical LR(1) States
    static void displayStates() {

        System.out.println("\nCANONICAL LR(1) ITEM SETS:");

        for (int i = 0; i < states.size(); i++) {

            System.out.println("\nI" + i + ":");

            for (Item item : states.get(i)) {

                Production p =
                        productions.get(item.production);

                String rhs = p.rhs;

                String dotted =
                        rhs.substring(0, item.dot)
                                + "."
                                + rhs.substring(item.dot);

                System.out.println(
                        "[" + p.lhs + " -> " + dotted
                                + ", " + item.lookahead + "]"
                );
            }
        }
    }

    // Add Action and Detect Conflicts
    static boolean addAction(
            int state, char symbol, String value) {

        String existing = action.get(state).get(symbol);

        if (existing != null && !existing.equals(value)) {

            System.out.println(
                    "CONFLICT at state " + state
                            + " on symbol " + symbol
            );

            return false;
        }

        action.get(state).put(symbol, value);

        return true;
    }

    // Construct CLR Parsing Table
    static boolean constructTable() {

        boolean valid = true;

        for (int i = 0; i < states.size(); i++) {

            action.put(i, new LinkedHashMap<>());
            goTo.put(i, new LinkedHashMap<>());
        }

        for (int i = 0; i < states.size(); i++) {

            // SHIFT actions
            for (char symbol : terminals) {

                if (symbol == '$') continue;

                Integer next = transitions.get(
                        i + "|" + symbol
                );

                if (next != null) {

                    valid &= addAction(
                            i, symbol, "S" + next
                    );
                }
            }

            // GOTO actions
            for (char symbol : nonTerminals) {

                Integer next = transitions.get(
                        i + "|" + symbol
                );

                if (next != null) {
                    goTo.get(i).put(symbol, next);
                }
            }

            // REDUCE and ACCEPT actions
            for (Item item : states.get(i)) {

                Production p =
                        productions.get(item.production);

                if (item.dot == p.rhs.length()) {

                    // Accept
                    if (item.production == 0) {

                        valid &= addAction(
                                i, '$', "ACC"
                        );
                    }

                    // Reduce on individual lookahead
                    else {

                        valid &= addAction(
                                i,
                                item.lookahead,
                                "R" + item.production
                        );
                    }
                }
            }
        }

        return valid;
    }

    // Display Parsing Table
    static void displayTable() {

        System.out.println("\nCLR(1) PARSING TABLE:");

        System.out.printf("%-10s", "STATE");

        for (char t : terminals) {
            System.out.printf("%-10s", t);
        }

        for (char nt : nonTerminals) {
            System.out.printf("%-10s", nt);
        }

        System.out.println();

        for (int i = 0; i < states.size(); i++) {

            System.out.printf("%-10d", i);

            for (char t : terminals) {

                System.out.printf(
                        "%-10s",
                        action.get(i).getOrDefault(t, "-")
                );
            }

            for (char nt : nonTerminals) {

                Integer value = goTo.get(i).get(nt);

                System.out.printf(
                        "%-10s",
                        value == null ? "-" : value.toString()
                );
            }

            System.out.println();
        }
    }

    // Perform CLR Parsing
    static void parse(String input) {

        Stack<Integer> stack = new Stack<>();

        stack.push(0);

        input += "$";

        int index = 0;

        System.out.println("\nPARSING PROCESS:");

        System.out.printf(
                "%-25s %-15s %-20s%n",
                "STACK", "INPUT", "ACTION"
        );

        while (index < input.length()) {

            int state = stack.peek();

            char symbol = input.charAt(index);

            String operation =
                    action.get(state).get(symbol);

            String remaining = input.substring(index);

            if (operation == null) {

                System.out.println("\nSTRING REJECTED!");
                return;
            }

            if (operation.equals("ACC")) {

                System.out.println("\nSTRING ACCEPTED!");
                return;
            }

            System.out.printf(
                    "%-25s %-15s %-20s%n",
                    stack, remaining, operation
            );

            if (operation.startsWith("S")) {

                int next = Integer.parseInt(
                        operation.substring(1)
                );

                stack.push(next);

                index++;

            } else if (operation.startsWith("R")) {

                int productionNumber = Integer.parseInt(
                        operation.substring(1)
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

                char lhs = p.lhs.charAt(0);

                int top = stack.peek();

                Integer next = goTo.get(top).get(lhs);

                if (next == null) {

                    System.out.println("\nSTRING REJECTED!");
                    return;
                }

                stack.push(next);

            } else {

                System.out.println("\nSTRING REJECTED!");
                return;
            }
        }

        System.out.println("\nSTRING REJECTED!");
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        initializeGrammar();

        calculateFirst();

        System.out.println("FIRST SETS:");

        for (char nt : nonTerminals) {
            System.out.println(
                    nt + " = " + first.get(nt)
            );
        }

        generateStates();

        displayStates();

        boolean valid = constructTable();

        displayTable();

        if (valid) {

            System.out.println("\nGrammar is CLR(1).");

            System.out.print(
                    "\nEnter input string (example: cdd): "
            );

            String input = sc.nextLine().trim();

            parse(input);

        } else {

            System.out.println(
                    "\nGrammar is NOT CLR(1)."
            );
        }

        sc.close();
    }
}
