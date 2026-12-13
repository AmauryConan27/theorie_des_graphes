package snowride.persistance;

/** Mise en forme des nombres dans les messages : séparateur de milliers espace (ENF-07). */
final class Format {
    private Format() {
    }

    static String entier(long n) {
        String s = Long.toString(Math.abs(n));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) {
                sb.append(' ');
            }
            sb.append(s.charAt(i));
        }
        return (n < 0 ? "-" : "") + sb;
    }
}
