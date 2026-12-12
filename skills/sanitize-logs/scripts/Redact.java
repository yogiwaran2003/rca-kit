import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;
import java.util.regex.*;

public class Redact {
    private final Map<String, String> ids = new HashMap<>();
    private final Map<String, Integer> counts = new TreeMap<>();

    private static final class Rule {
        final String type; final Pattern p; final Function<String, String> key;
        Rule(String type, String regex, Function<String, String> key) {
            this.type = type; this.p = Pattern.compile(regex); this.key = key;
        }
    }

    private static final List<Rule> RULES = List.of(
        new Rule("TOKEN", "(?<v>eyJ[\\w-]+\\.[\\w-]+\\.[\\w-]*)", v -> v),
        new Rule("TOKEN", "(?i)\\b(?:Bearer|Basic)[ \\t]+(?<v>[A-Za-z0-9._~+/=-]{8,})", v -> v.matches("[A-Za-z]+") ? null : v),
        new Rule("KEY", "\\b(?<v>AKIA[0-9A-Z]{16}|gh[pousr]_[A-Za-z0-9]{20,}|sk-[A-Za-z0-9_-]{20,})", v -> v),
        new Rule("SECRET", "(?i)(?:password|passwd|pwd|secret|api[_-]?key|token)[\"']?\\s*[=:]\\s*[\"']?(?<v>[^\\s\"'&,;}\\]<]{3,})", v -> v),
        new Rule("EMAIL", "(?<v>[A-Za-z0-9._+-]+(?:@|%40)[A-Za-z0-9.-]+\\.[A-Za-z]{2,})", v -> v.toLowerCase().replace("%40", "@")),
        new Rule("CARD", "(?<v>(?:[*xX]{4}[ -]?){2,3}\\d{4})", v -> v.substring(v.length() - 4)),
        new Rule("CARD", "(?<![\\w.])(?<v>\\d(?:[ -]?\\d){12,18})(?!\\w)", v -> luhn(digits(v)) ? digits(v) : null),
        new Rule("IP", "(?<![\\w.])(?<v>(?:(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1?\\d?\\d))(?!\\w|\\.\\d)",
                v -> v.equals("127.0.0.1") || v.equals("0.0.0.0") ? null : v),
        new Rule("IP", "(?<![\\w:])(?<v>(?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}|(?:[0-9a-fA-F]{1,4}:){1,6}:(?:[0-9a-fA-F]{1,4}(?::[0-9a-fA-F]{1,4}){0,5})?)(?![\\w:])", v -> v.toLowerCase()),
        new Rule("PHONE", "(?i)(?:phone|mobile|msisdn)[\"']?\\s*[=:]\\s*[\"']?(?<v>\\+?\\d[\\d .-]{6,16}\\d)", Redact::phone),
        new Rule("PHONE", "(?<![\\w.+])(?<v>\\+\\d{1,3}(?:[ .-]?\\(?\\d{2,12}\\)?){1,4})", Redact::phone),
        new Rule("PHONE", "(?<!\\w)(?<v>\\(?\\d{3}\\)?[ .-]\\d{3}-\\d{4})(?!\\d)", Redact::phone),
        new Rule("PHONE", "(?<![\\w.-])(?<v>[6-9]\\d{4}[ -]?\\d{5})(?![\\w-]|\\.\\d)", Redact::phone),
        new Rule("ACCOUNT", "(?i)\\baccount(?:[ _-]?(?:id|no|number))?[\"']?\\s*[=:#]?\\s*[\"']?(?<v>[A-Z]{2,5}-\\d{3,})", v -> v),
        new Rule("USER", "\\b(?:user|username)=(?<v>[A-Za-z][\\w.-]+)", v -> v));

    private static final List<Pattern> NAME_SOURCES = List.of(
        Pattern.compile("\\bCustomer[\\{\\[(][^}\\n]*?\\bname=['\"]?(?<v>[^'\",}\\])\\n]+)"),
        Pattern.compile("(?i)\\b(?:customer|full|first|last|contact)_?name[\"']?\\s*[=:]\\s*[\"']?(?<v>[^\"',}\\]\\n<@]{3,60})"),
        Pattern.compile("(?m)^[*#> \\t-]*(?:Customer|Reported by|Reporter|Contact)[ \\t]*:[* \\t]*(?<v>\\p{Lu}[\\p{L}'.-]*(?:[ \\t]+\\p{Lu}[\\p{L}'.&-]*){0,4})(?=[ \\t]*(?:<|\\(|,|\\r?$))"));

    private static String digits(String v) { return v.replaceAll("\\D", ""); }

    private static String phone(String v) {
        String d = digits(v);
        return d.length() >= 8 && d.length() <= 15 ? d : null;
    }

    private static boolean luhn(String d) {
        int sum = 0;
        for (int i = 0; i < d.length(); i++) {
            int n = d.charAt(d.length() - 1 - i) - '0';
            if (i % 2 == 1) { n *= 2; if (n > 9) n -= 9; }
            sum += n;
        }
        return sum % 10 == 0;
    }

    private String id(String type, String key) {
        return ids.computeIfAbsent(type + ":" + key,
                k -> "<" + type + "_" + counts.merge(type, 1, Integer::sum) + ">");
    }

    private String sub(String text, Rule r) {
        Matcher m = r.p.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String repl = m.group();
            String key = r.key.apply(m.group("v"));
            if (key != null) {
                repl = repl.substring(0, m.start("v") - m.start()) + id(r.type, key)
                        + repl.substring(m.end("v") - m.start());
            }
            m.appendReplacement(out, Matcher.quoteReplacement(repl));
        }
        m.appendTail(out);
        return out.toString();
    }

    public static void main(String[] args) throws IOException {
        Path out = null;
        List<Path> files = new ArrayList<>();
        Set<String> names = new LinkedHashSet<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--out") && i + 1 < args.length) out = Paths.get(args[++i]);
            else if (args[i].equals("--names") && i + 1 < args.length)
                Files.readAllLines(Paths.get(args[++i])).forEach(n -> names.add(n.trim()));
            else files.add(Paths.get(args[i]));
        }
        if (files.isEmpty()) {
            System.err.println("usage: java Redact.java [--names FILE] [--out DIR] FILE...");
            System.exit(2);
        }
        List<String> texts = new ArrayList<>();
        for (Path f : files) texts.add(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
        for (String t : texts)
            for (Pattern p : NAME_SOURCES) {
                Matcher m = p.matcher(t);
                while (m.find()) names.add(m.group("v").trim());
            }
        names.removeIf(n -> n.length() < 3 || n.replaceAll("[^\\p{L}]", "").length() < 2
                || n.toLowerCase().matches("null|unknown|none|n/a|undefined|redacted"));
        List<String> ordered = new ArrayList<>(names);
        ordered.sort(Comparator.comparingInt(String::length).reversed());

        if (out == null) out = Files.createTempDirectory("rca-redacted-");
        Files.createDirectories(out);
        Redact redact = new Redact();
        for (int i = 0; i < files.size(); i++) {
            String t = texts.get(i);
            for (Rule r : RULES) t = redact.sub(t, r);
            for (String n : ordered) {
                Rule r = new Rule("NAME", "(?iu)(?<![\\p{L}\\p{N}])(?<v>" + Pattern.quote(n) + ")(?![\\p{L}\\p{N}])", String::toLowerCase);
                t = redact.sub(t, r);
            }
            Path target = out.resolve((i + 1) + "-" + files.get(i).getFileName());
            Files.write(target, t.getBytes(StandardCharsets.UTF_8));
            System.out.println(target);
        }
        System.out.println("redacted: " + redact.counts);
    }
}
