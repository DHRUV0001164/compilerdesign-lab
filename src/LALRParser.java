
import java.util.*;

public class LALRParser {

    static class Production {
        char lhs;
        String rhs;

        Production(char lhs, String rhs) {
            this.lhs = lhs;
            this.rhs = rhs;
        }

        public String toString() {
            return lhs + " -> " + rhs;
        }
    }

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

    static ArrayList<Production> productions = new ArrayList<>();
    static Set<Character> nonTerminals = new LinkedHashSet<>();
    static Set<Character> terminals = new LinkedHashSet<>();
    static Map<Character, Set<Character>> first = new LinkedHashMap<>();

    static ArrayList<Set<Item>> clrStates = new ArrayList<>();
    static Map<String, Integer> clrTransitions = new LinkedHashMap<>();

    static ArrayList<Set<Item>> lalrStates = new ArrayList<>();
    static Map<String, Integer> lalrTransitions = new LinkedHashMap<>();

    static Map<String, String> action = new LinkedHashMap<>();
    static Map<String, Integer> goTo = new LinkedHashMap<>();

    static String key(int state, char symbol) {
        return state + "," + symbol;
    }

    static void initializeGrammar() {
        productions.add(new Production('Z', "S"));
        productions.add(new Production('S', "CC"));
        productions.add(new Production('C', "cC"));
        productions.add(new Production('C', "d"));

        nonTerminals.addAll(Arrays.asList('Z', 'S', 'C'));
        terminals.addAll(Arrays.asList('c', 'd', '$'));

        for (char nt : nonTerminals) {
            first.put(nt, new LinkedHashSet<>());
        }

        boolean changed;
        do {
            changed = false;

            for (Production p : productions) {
                char firstSymbol = p.rhs.charAt(0);

                if (terminals.contains(firstSymbol)) {
                    changed |= first.get(p.lhs).add(firstSymbol);
                } else {
                    changed |= first.get(p.lhs).addAll(first.get(firstSymbol));
                }
            }
        } while (changed);
    }

    // FIRST of a sequence. This grammar has no epsilon productions.
    static Set<Character> firstOfSequence(String sequence) {
        Set<Character> result = new LinkedHashSet<>();

        for (char symbol : sequence.toCharArray()) {
            if (terminals.contains(symbol)) {
                result.add(symbol);
                break;
            } else {
                result.addAll(first.get(symbol));
                break;
            }
        }

        return result;
    }

    static Set<Item> closure(Set<Item> items) {
        Set<Item> result = new LinkedHashSet<>(items);
        boolean changed;

        do {
            changed = false;
            Set<Item> additions = new LinkedHashSet<>();

            for (Item item : result) {
                Production p = productions.get(item.production);

                if (item.dot >= p.rhs.length()) continue;

                char next = p.rhs.charAt(item.dot);

                if (!nonTerminals.contains(next)) continue;

                String beta = p.rhs.substring(item.dot + 1);
                Set<Character> lookaheads =
                        firstOfSequence(beta + item.lookahead);

                for (int i = 0; i < productions.size(); i++) {
                    if (productions.get(i).lhs == next) {
                        for (char la : lookaheads) {
                            Item newItem = new Item(i, 0, la);
                            if (!result.contains(newItem)) {
                                additions.add(newItem);
                            }
                        }
                    }
                }
            }

            if (!additions.isEmpty()) {
                result.addAll(additions);
                changed = true;
            }
        } while (changed);

        return result;
    }

    static Set<Item> goTo(Set<Item> state, char symbol) {
        Set<Item> moved = new LinkedHashSet<>();

        for (Item item : state) {
            Production p = productions.get(item.production);

            if (item.dot < p.rhs.length()
                    && p.rhs.charAt(item.dot) == symbol) {
                moved.add(new Item(
                        item.production, item.dot + 1, item.lookahead));
            }
        }

        return moved.isEmpty() ? moved : closure(moved);
    }

    static String coreKey(Set<Item> state) {
        List<String> core = new ArrayList<>();

        for (Item item : state) {
            core.add(item.production + ":" + item.dot);
        }

        Collections.sort(core);
        return String.join("|", core);
    }

    static void buildCLRStates() {
        Set<Item> initial = new LinkedHashSet<>();
        initial.add(new Item(0, 0, '$'));

        clrStates.add(closure(initial));

        for (int i = 0; i < clrStates.size(); i++) {
            Set<Item> state = clrStates.get(i);
            Set<Character> symbols = new LinkedHashSet<>();

            for (Item item : state) {
                Production p = productions.get(item.production);

                if (item.dot < p.rhs.length()) {
                    symbols.add(p.rhs.charAt(item.dot));
                }
            }

            for (char symbol : symbols) {
                Set<Item> nextState = goTo(state, symbol);
                if (nextState.isEmpty()) continue;

                int target = -1;

                for (int j = 0; j < clrStates.size(); j++) {
                    if (clrStates.get(j).equals(nextState)) {
                        target = j;
                        break;
                    }
                }

                if (target == -1) {
                    target = clrStates.size();
                    clrStates.add(nextState);
                }

                clrTransitions.put(key(i, symbol), target);
            }
        }
    }

    static void mergeCLRStates() {
        Map<String, Integer> coreToMerged = new LinkedHashMap<>();
        int[] mapping = new int[clrStates.size()];

        for (int i = 0; i < clrStates.size(); i++) {
            String core = coreKey(clrStates.get(i));

            if (!coreToMerged.containsKey(core)) {
                int newId = lalrStates.size();
                coreToMerged.put(core, newId);
                lalrStates.add(new LinkedHashSet<>());
            }

            int mergedId = coreToMerged.get(core);
            mapping[i] = mergedId;
            lalrStates.get(mergedId).addAll(clrStates.get(i));
        }

        for (Map.Entry<String, Integer> entry : clrTransitions.entrySet()) {
            String[] parts = entry.getKey().split(",");
            int oldFrom = Integer.parseInt(parts[0]);
            char symbol = parts[1].charAt(0);
            int oldTo = entry.getValue();

            int newFrom = mapping[oldFrom];
            int newTo = mapping[oldTo];

            String transitionKey = key(newFrom, symbol);
            Integer previous = lalrTransitions.putIfAbsent(
                    transitionKey, newTo);

            if (previous != null && previous != newTo) {
                throw new RuntimeException("Invalid merged transition.");
            }
        }
    }

    static void addAction(int state, char terminal, String value) {
        String k = key(state, terminal);
        String old = action.putIfAbsent(k, value);

        if (old != null && !old.equals(value)) {
            throw new RuntimeException(
                    "Parsing conflict in state " + state
                            + " on symbol " + terminal
                            + ": " + old + " / " + value);
        }
    }

    static void buildParsingTable() {
        for (int i = 0; i < lalrStates.size(); i++) {
            for (Map.Entry<String, Integer> entry
                    : lalrTransitions.entrySet()) {

                String[] parts = entry.getKey().split(",");
                int from = Integer.parseInt(parts[0]);
                char symbol = parts[1].charAt(0);

                if (from != i) continue;

                if (terminals.contains(symbol) && symbol != '$') {
                    addAction(i, symbol, "S" + entry.getValue());
                } else if (nonTerminals.contains(symbol)) {
                    goTo.put(key(i, symbol), entry.getValue());
                }
            }

            for (Item item : lalrStates.get(i)) {
                Production p = productions.get(item.production);

                if (item.dot == p.rhs.length()) {
                    if (item.production == 0 && item.lookahead == '$') {
                        addAction(i, '$', "ACC");
                    } else if (item.production != 0) {
                        addAction(i, item.lookahead,
                                "R" + item.production);
                    }
                }
            }
        }
    }

    static void displayTable() {
        System.out.println("\nLALR(1) PARSING TABLE");
        System.out.printf("%-8s %-8s %-8s %-8s %-8s %-8s%n",
                "State", "c", "d", "$", "S", "C");

        for (int i = 0; i < lalrStates.size(); i++) {
            System.out.printf("%-8d", i);

            for (char symbol : new char[]{'c', 'd', '$'}) {
                System.out.printf("%-8s",
                        action.getOrDefault(key(i, symbol), ""));
            }

            for (char symbol : new char[]{'S', 'C'}) {
                Integer value = goTo.get(key(i, symbol));
                System.out.printf("%-8s",
                        value == null ? "" : value.toString());
            }

            System.out.println();
        }
    }

    static boolean parse(String input) {
        input += "$";

        Stack<Integer> stack = new Stack<>();
        stack.push(0);

        int index = 0;

        System.out.println("\nSTACK\t\tINPUT\t\tACTION");

        while (true) {
            int state = stack.peek();
            char symbol = input.charAt(index);

            String act = action.get(key(state, symbol));

            System.out.printf("%s\t\t%s\t\t%s%n",
                    stack, input.substring(index),
                    act == null ? "ERROR" : act);

            if (act == null) return false;

            if (act.equals("ACC")) return true;

            if (act.startsWith("S")) {
                int nextState = Integer.parseInt(act.substring(1));
                stack.push(nextState);
                index++;
            } else if (act.startsWith("R")) {
                int productionIndex =
                        Integer.parseInt(act.substring(1));

                Production p = productions.get(productionIndex);

                for (int j = 0; j < p.rhs.length(); j++) {
                    if (stack.isEmpty()) return false;
                    stack.pop();
                }

                if (stack.isEmpty()) return false;

                Integer nextState =
                        goTo.get(key(stack.peek(), p.lhs));

                if (nextState == null) return false;

                stack.push(nextState);
            }
        }
    }

    public static void main(String[] args) {
        initializeGrammar();
        buildCLRStates();
        mergeCLRStates();
        buildParsingTable();

        System.out.println("Number of CLR(1) states: "
                + clrStates.size());
        System.out.println("Number of LALR(1) states: "
                + lalrStates.size());

        displayTable();

        Scanner sc = new Scanner(System.in);
        System.out.print("\nEnter input string (c and d only): ");
        String input = sc.nextLine().replaceAll("\\s+", "");

        if (!input.matches("[cd]+")) {
            System.out.println("Invalid input symbols.");
            return;
        }

        if (parse(input)) {
            System.out.println("\nSTRING ACCEPTED");
        } else {
            System.out.println("\nSTRING REJECTED");
        }

        sc.close();
    }
}
