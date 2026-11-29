
import java.util.*;

public class OperatorPrecedenceParser {

    static char[][] table = new char[6][6];

    static String terminals = "+*()i$";

    static int index(char c) {
        return terminals.indexOf(c);
    }

    static void initializeTable() {
        // Rows: stack terminal
        // Columns: input terminal

        set('+', '+', '>');
        set('+', '*', '<');
        set('+', '(', '<');
        set('+', ')', '>');
        set('+', 'i', '<');
        set('+', '$', '>');

        set('*', '+', '>');
        set('*', '*', '>');
        set('*', '(', '<');
        set('*', ')', '>');
        set('*', 'i', '<');
        set('*', '$', '>');

        set('(', '+', '<');
        set('(', '*', '<');
        set('(', '(', '<');
        set('(', ')', '=');
        set('(', 'i', '<');

        set(')', '+', '>');
        set(')', '*', '>');
        set(')', ')', '>');
        set(')', '$', '>');

        set('i', '+', '>');
        set('i', '*', '>');
        set('i', ')', '>');
        set('i', '$', '>');

        set('$', '+', '<');
        set('$', '*', '<');
        set('$', '(', '<');
        set('$', 'i', '<');
        set('$', '$', '=');
    }

    static void set(char row, char col, char relation) {
        table[index(row)][index(col)] = relation;
    }

    static char relation(char a, char b) {
        int r = index(a);
        int c = index(b);

        if (r == -1 || c == -1) return ' ';

        return table[r][c];
    }

    static boolean isTerminal(char c) {
        return terminals.indexOf(c) != -1;
    }

    static int topTerminalIndex(String stack) {
        for (int i = stack.length() - 1; i >= 0; i--) {
            if (isTerminal(stack.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    static boolean reduce(StringBuilder stack) {
        int right = stack.length() - 1;

        // Find the rightmost terminal in the stack.
        int lastTerminal = topTerminalIndex(stack.toString());

        if (lastTerminal == -1) return false;

        // Find the left boundary of the handle.
        int leftTerminal = lastTerminal;

        while (true) {
            int previousTerminal = -1;

            for (int i = leftTerminal - 1; i >= 0; i--) {
                if (isTerminal(stack.charAt(i))) {
                    previousTerminal = i;
                    break;
                }
            }

            if (previousTerminal == -1) return false;

            char rel = relation(
                    stack.charAt(previousTerminal),
                    stack.charAt(leftTerminal));

            if (rel == '<') {
                leftTerminal = previousTerminal;
                break;
            }

            if (rel == '=') {
                leftTerminal = previousTerminal;
                continue;
            }

            return false;
        }

        String handle = stack.substring(leftTerminal + 1, right + 1);

        if (handle.equals("i")
                || handle.equals("E+E")
                || handle.equals("E*E")
                || handle.equals("(E)")) {

            stack.delete(leftTerminal + 1, right + 1);
            stack.insert(leftTerminal + 1, 'E');

            return true;
        }

        return false;
    }

    static boolean parse(String input) {

        input = input.replaceAll("\\s+", "");

        if (input.isEmpty()) return false;

        // Convert identifiers into i.
        StringBuilder normalized = new StringBuilder();

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (Character.isLetterOrDigit(c)) {
                normalized.append('i');
            } else if ("+*()".indexOf(c) >= 0) {
                normalized.append(c);
            } else {
                return false;
            }
        }

        input = normalized.toString() + "$";

        StringBuilder stack = new StringBuilder("$");
        int pointer = 0;

        System.out.printf("%-20s %-20s %-15s%n",
                "STACK", "INPUT", "ACTION");

        while (true) {

            char currentInput = input.charAt(pointer);

            int topIndex = topTerminalIndex(stack.toString());

            if (topIndex == -1) return false;

            char top = stack.charAt(topIndex);

            if (stack.toString().equals("$E")
                    && currentInput == '$') {

                System.out.printf("%-20s %-20s %-15s%n",
                        stack, input.substring(pointer), "ACCEPT");

                return true;
            }

            char rel = relation(top, currentInput);

            if (rel == '<' || rel == '=') {

                System.out.printf("%-20s %-20s %-15s%n",
                        stack, input.substring(pointer), "SHIFT");

                stack.append(currentInput);
                pointer++;

            } else if (rel == '>') {

                System.out.printf("%-20s %-20s %-15s%n",
                        stack, input.substring(pointer), "REDUCE");

                if (!reduce(stack)) return false;

            } else {

                System.out.printf("%-20s %-20s %-15s%n",
                        stack, input.substring(pointer), "ERROR");

                return false;
            }
        }
    }

    public static void main(String[] args) {

        initializeTable();

        Scanner sc = new Scanner(System.in);

        System.out.print("Enter expression: ");
        String input = sc.nextLine();

        if (parse(input)) {
            System.out.println("\nExpression is VALID.");
        } else {
            System.out.println("\nExpression is INVALID.");
        }

        sc.close();
    }
}
