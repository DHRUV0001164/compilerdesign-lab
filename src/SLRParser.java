
import java.util.*;

public class SLRParser {

    static class Production {
        String lhs, rhs;

        Production(String lhs, String rhs) {
            this.lhs = lhs;
            this.rhs = rhs;
        }

        public String toString() {
            return lhs + " -> " + rhs;
        }
    }

    static class Item {
        int production, dot;

        Item(int production, int dot) {
            this.production = production;
            this.dot = dot;
        }

        public boolean equals(Object obj) {
            if (!(obj instanceof Item)) return false;

            Item other = (Item) obj;

            return production == other.production &&
                    dot == other.dot;
        }

        public int hashCode() {
            return Objects.hash(production, dot);
        }
    }

    static List<Production> productions = new ArrayList<>();

    static List<Set<Item>> states = new ArrayList<>();

    static Set<Character> nonTerminals = new LinkedHashSet<>();
    static Set<Character> terminals = new LinkedHashSet<>();

    static Map<Character, Set<Character>> first = new LinkedHashMap<>();
    static Map<Character, Set<Character>> follow = new LinkedHashMap<>();

    static Map<String, Integer> transitions = new LinkedHashMap<>();

    static Map<Integer, Map<Character, String>> action =
            new LinkedHashMap<>();

    static Map<Integer, Map<Character, Integer>> goTo =
            new LinkedHashMap<>();

    static char startSymbol = 'S';

    // Initialize grammar
    static void initializeGrammar() {

        productions.add(new Production("Z", "S")); // Augmented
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

        for (char nt : nonTerminals) {
            first.put(nt, new LinkedHashSet<>());
            follow.put(nt, new LinkedHashSet<>());
        }
    }

    // Calculate FIRST sets
    static void calculateFirst() {

        boolean changed;

        do {
            changed = false;

            for (Production p : productions) {

                char lhs = p.lhs.charAt(0);
                char firstSymbol = p.rhs.charAt(0);

                if (terminals.contains(firstSymbol)) {

                    if (first.get(lhs).add(firstSymbol)) {
                        changed = true;
                    }

                } else {

                    if (first.get(lhs).addAll(
                            first.get(firstSymbol))) {
                        changed = true;
                    }
                }
            }

        } while (changed);
    }

    // Calculate FOLLOW sets
    static void calculateFollow() {

        follow.get(startSymbol).add('$');

        boolean changed;

        do {
            changed = false;

            for (Production p : productions) {

                char lhs = p.lhs.charAt(0);
                String rhs = p.rhs;

                for (int i = 0; i < rhs.length(); i++) {

                    char symbol = rhs.charAt(i);

                    if (!nonTerminals.contains(symbol)) {
                        continue;
                    }

                    if (i + 1 < rhs.length()) {

                        char next = rhs.charAt(i + 1);

                        if (terminals.contains(next)) {

                            if (follow.get(symbol).add(next)) {
                                changed = true;
                            }

                        } else {

                            if (follow.get(symbol).addAll(
                                    first.get(next))) {
                                changed = true;
                            }
                        }

                    } else {

                        if (follow.get(symbol).addAll(
                                follow.get(lhs))) {
                            changed = true;
                        }
                    }
                }
            }

        } while (changed);
    }

    // Display FIRST and FOLLOW
    static void displaySets() {

        System.out.println("\nFIRST SETS:");

        for (char nt : nonTerminals) {
            System.out.println(nt + " = " + first.get(nt));
        }

        System.out.println("\nFOLLOW SETS:");

        for (char nt : nonTerminals) {
            System.out.println(nt + " = " + follow.get(nt));
        }
    }

    // Get symbol after dot
    static Character symbolAfterDot(Item item) {

        String rhs = productions.get(item.production).rhs;

        if (item.dot >= rhs.length()) {
            return null;
        }

        return rhs.charAt(item.dot);
    }

    // Calculate Closure
    static Set<Item> closure(Set<Item> items) {

        Set<Item> result = new LinkedHashSet<>(items);

        boolean changed;

        do {
            changed = false;

            List<Item> current = new ArrayList<>(result);

            for (Item item : current) {

                Character symbol = symbolAfterDot(item);

                if (symbol != null &&
                        nonTerminals.contains(symbol)) {

                    for (int i = 1; i < productions.size(); i++) {

                        if (productions.get(i).lhs.charAt(0)
                                == symbol) {

                            if (result.add(new Item(i, 0))) {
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
    static Set<Item> gotoState(Set<Item> items, char symbol) {

        Set<Item> moved = new LinkedHashSet<>();

        for (Item item : items) {

            Character next = symbolAfterDot(item);

            if (next != null && next == symbol) {
                moved.add(new Item(item.production, item.dot + 1));
            }
        }

        if (moved.isEmpty()) {
            return moved;
        }

        return closure(moved);
    }

    // Generate canonical LR(0) states
    static void generateStates() {

        Set<Item> initial = new LinkedHashSet<>();

        initial.add(new Item(0, 0));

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

    // Display LR(0) item sets
    static void displayStates() {

        System.out.println("\nCANONICAL LR(0) ITEM SETS:");

        for (int i = 0; i < states.size(); i++) {

            System.out.println("\nI" + i + ":");

            for (Item item : states.get(i)) {

                Production p = productions.get(item.production);

                String rhs = p.rhs;

                String dotted =
                        rhs.substring(0, item.dot) + "." +
                                rhs.substring(item.dot);

                System.out.println(p.lhs + " -> " + dotted);
            }
        }
    }

    // Add action and detect conflicts
    static boolean addAction(int state, char symbol,
                             String value) {

        String existing = action.get(state).get(symbol);

        if (existing != null && !existing.equals(value)) {

            System.out.println("PARSING CONFLICT at state "
                    + state + " on " + symbol);

            return false;
        }

        action.get(state).put(symbol, value);

        return true;
    }

    // Construct SLR parsing tables
    static boolean constructTable() {

        boolean valid = true;

        for (int i = 0; i < states.size(); i++) {

            action.put(i, new LinkedHashMap<>());
            goTo.put(i, new LinkedHashMap<>());
        }

        for (int i = 0; i < states.size(); i++) {

            // SHIFT and GOTO
            for (char symbol : terminals) {

                Integer next = transitions.get(
                        i + "|" + symbol
                );

                if (next != null) {

                    valid &= addAction(
                            i, symbol, "S" + next
                    );
                }
            }

            for (char symbol : nonTerminals) {

                Integer next = transitions.get(
                        i + "|" + symbol
                );

                if (next != null) {
                    goTo.get(i).put(symbol, next);
                }
            }

            // REDUCE and ACCEPT
            for (Item item : states.get(i)) {

                Production p = productions.get(item.production);

                if (item.dot == p.rhs.length()) {

                    // Accept
                    if (item.production == 0) {

                        valid &= addAction(
                                i, '$', "ACC"
                        );
                    }

                    // Reduce only on FOLLOW(lhs)
                    else {

                        char lhs = p.lhs.charAt(0);

                        for (char symbol : follow.get(lhs)) {

                            valid &= addAction(
                                    i, symbol,
                                    "R" + item.production
                            );
                        }
                    }
                }
            }
        }

        return valid;
    }

    // Display SLR Parsing Table
    static void displayTable() {

        System.out.println("\nSLR(1) PARSING TABLE:");

        System.out.printf("%-10s", "STATE");

        for (char t : terminals) {
            System.out.printf("%-10s", t);
        }

        System.out.printf("%-10s%-10s%n", "S", "C");

        for (int i = 0; i < states.size(); i++) {

            System.out.printf("%-10d", i);

            for (char t : terminals) {

                System.out.printf("%-10s",
                        action.get(i).getOrDefault(t, "-"));
            }

            for (char nt : Arrays.asList('S', 'C')) {

                Integer value = goTo.get(i).get(nt);

                System.out.printf("%-10s",
                        value == null ? "-" : value.toString());
            }

            System.out.println();
        }
    }

    // Perform SLR parsing
    static void parse(String input) {

        Stack<Integer> stack = new Stack<>();

        stack.push(0);

        input += "$";

        int index = 0;

        System.out.println("\nPARSING PROCESS:");

        System.out.printf("%-25s %-15s %-20s%n",
                "STACK", "INPUT", "ACTION");

        while (index < input.length()) {

            int state = stack.peek();

            char symbol = input.charAt(index);

            String operation = action.get(state).get(symbol);

            String remaining = input.substring(index);

            if (operation == null) {
                System.out.println("\nSTRING REJECTED!");
                return;
            }

            if (operation.equals("ACC")) {
                System.out.println("\nSTRING ACCEPTED!");
                return;
            }

            System.out.printf("%-25s %-15s %-20s%n",
                    stack, remaining, operation);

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

                Production p = productions.get(productionNumber);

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
            }
        }

        System.out.println("\nSTRING REJECTED!");
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        initializeGrammar();

        calculateFirst();
        calculateFollow();

        displaySets();

        generateStates();

        displayStates();

        boolean valid = constructTable();

        displayTable();

        if (valid) {

            System.out.println("\nGrammar is SLR(1).");

            System.out.print(
                    "\nEnter input string (example: cdd): "
            );

            String input = sc.nextLine().trim();

            parse(input);

        } else {

            System.out.println(
                    "\nGrammar is NOT SLR(1)."
            );
        }

        sc.close();
    }
}
