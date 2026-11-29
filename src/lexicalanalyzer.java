
import java.util.*;

public class lexicalanalyzer {

    static Set<String> keywords = new HashSet<>(Arrays.asList(
            "abstract", "assert", "boolean", "break", "byte",
            "case", "catch", "char", "class", "const",
            "continue", "default", "do", "double", "else",
            "enum", "extends", "final", "finally", "float",
            "for", "if", "implements", "import", "instanceof",
            "int", "interface", "long", "native", "new",
            "package", "private", "protected", "public",
            "return", "short", "static", "strictfp", "super",
            "switch", "synchronized", "this", "throw", "throws",
            "transient", "try", "void", "volatile", "while",
            "var", "record", "sealed", "permits", "yield"
    ));

    static String[] operators = {
            ">>>=", "<<=", ">>=", "==", "!=", ">=", "<=",
            "++", "--", "&&", "||", "+=", "-=", "*=", "/=",
            "%=", "&=", "|=", "^=", "<<", ">>>", ">>",
            "+", "-", "*", "/", "%", "=", ">", "<",
            "!", "&", "|", "^", "~", "?", ":", "->"
    };

    static String specialSymbols = "(){}[];,.";

    static void analyze(String code) {

        int i = 0;
        int n = code.length();

        System.out.printf("%-20s %-20s%n", "LEXEME", "TOKEN TYPE");
        System.out.println("----------------------------------------");

        while (i < n) {

            char ch = code.charAt(i);

            // Ignore whitespace
            if (Character.isWhitespace(ch)) {
                i++;
                continue;
            }

            // Single-line comment
            if (ch == '/' && i + 1 < n &&
                    code.charAt(i + 1) == '/') {

                while (i < n && code.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }

            // Multi-line comment
            if (ch == '/' && i + 1 < n &&
                    code.charAt(i + 1) == '*') {

                i += 2;

                while (i + 1 < n &&
                        !(code.charAt(i) == '*' &&
                                code.charAt(i + 1) == '/')) {
                    i++;
                }

                if (i + 1 < n) {
                    i += 2;
                }

                continue;
            }

            // Identifier or Keyword
            if (Character.isLetter(ch) || ch == '_'
                    || ch == '$') {

                int start = i;

                while (i < n &&
                        (Character.isLetterOrDigit(code.charAt(i))
                                || code.charAt(i) == '_'
                                || code.charAt(i) == '$')) {
                    i++;
                }

                String word = code.substring(start, i);

                if (keywords.contains(word)) {
                    printToken(word, "KEYWORD");
                } else if (word.equals("true")
                        || word.equals("false")
                        || word.equals("null")) {
                    printToken(word, "CONSTANT");
                } else {
                    printToken(word, "IDENTIFIER");
                }

                continue;
            }

            // Numeric Constants
            if (Character.isDigit(ch)) {

                int start = i;

                while (i < n &&
                        Character.isDigit(code.charAt(i))) {
                    i++;
                }

                // Decimal part
                if (i < n && code.charAt(i) == '.'
                        && i + 1 < n
                        && Character.isDigit(code.charAt(i + 1))) {

                    i++;

                    while (i < n &&
                            Character.isDigit(code.charAt(i))) {
                        i++;
                    }
                }

                // Exponent part
                if (i < n && (code.charAt(i) == 'e'
                        || code.charAt(i) == 'E')) {

                    int expStart = i;
                    i++;

                    if (i < n && (code.charAt(i) == '+'
                            || code.charAt(i) == '-')) {
                        i++;
                    }

                    int digitStart = i;

                    while (i < n &&
                            Character.isDigit(code.charAt(i))) {
                        i++;
                    }

                    if (digitStart == i) {
                        i = expStart;
                    }
                }

                // Optional numeric suffix
                if (i < n && "fFdDlL".indexOf(code.charAt(i)) >= 0) {
                    i++;
                }

                printToken(code.substring(start, i), "CONSTANT");
                continue;
            }

            // String Literal
            if (ch == '"') {

                int start = i++;
                boolean closed = false;

                while (i < n) {

                    if (code.charAt(i) == '\\') {
                        i += 2;
                    } else if (code.charAt(i) == '"') {
                        i++;
                        closed = true;
                        break;
                    } else {
                        i++;
                    }
                }

                String token = code.substring(start, Math.min(i, n));

                printToken(token, closed
                        ? "STRING LITERAL" : "INVALID STRING");
                continue;
            }

            // Character Literal
            if (ch == '\'') {

                int start = i++;
                boolean closed = false;

                while (i < n) {

                    if (code.charAt(i) == '\\') {
                        i += 2;
                    } else if (code.charAt(i) == '\'') {
                        i++;
                        closed = true;
                        break;
                    } else {
                        i++;
                    }
                }

                String token = code.substring(start, Math.min(i, n));

                printToken(token, closed
                        ? "CHARACTER LITERAL" : "INVALID CHARACTER");
                continue;
            }

            // Operators (Longest match first)
            boolean found = false;

            for (String op : operators) {

                if (code.startsWith(op, i)) {
                    printToken(op, "OPERATOR");
                    i += op.length();
                    found = true;
                    break;
                }
            }

            if (found) {
                continue;
            }

            // Special Symbols
            if (specialSymbols.indexOf(ch) >= 0) {
                printToken(String.valueOf(ch), "SPECIAL SYMBOL");
                i++;
                continue;
            }

            // Unknown character
            printToken(String.valueOf(ch), "UNKNOWN");
            i++;
        }
    }

    static void printToken(String lexeme, String type) {
        System.out.printf("%-20s %-20s%n", lexeme, type);
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.println("LEXICAL ANALYZER");
        System.out.println("Enter source code (type END on a new line to finish):");

        StringBuilder code = new StringBuilder();

        while (sc.hasNextLine()) {
            String line = sc.nextLine();

            if (line.equals("END")) {
                break;
            }

            code.append(line).append("\n");
        }

        System.out.println("\nTOKEN IDENTIFICATION:");
        analyze(code.toString());

        sc.close();
    }
}
