package com.silverignis.glossary;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Game terms that earn an explanation wherever they appear in description
 *  text. Descriptions stay plain; {@link #markup} styles each term in place
 *  and {@link #termsIn} lists the ones a text mentions, for side cards.
 *  Any word or phrase added to {@link #TERMS} lights up everywhere. */
public final class Glossary {

    /** TextraTypist markup opened before a term; every span closes with "[ ]"
     *  (reset), which also ends any {EFFECT} an override opens. */
    // ponytail: UiTheme.GOLD's hex repeated here so this file stays libGDX-free and main() runs bare.
    // No [*]: TextraTypist 2.2.14 draws faux bold with a hardcoded 1-unit offset, unusable on the
    // world-unit stage (and the body fonts are already the Bold TTF). Weight needs a real bold face.
    private static final String DEFAULT_OPEN = "[#ffd81d]";
    private static final String CLOSE = "[ ]";

    public record Term(String name, String definition, String open) {
        public Term(String name, String definition) { this(name, definition, DEFAULT_OPEN); }
    }

    private static final List<Term> TERMS = List.of(
        // skill keywords
        new Term("Surge",      "Triggers in position X of a loaded burst."),
        new Term("Overheat",   "Automatically spends X mana on cast if available."),
        new Term("Cultivate",  "Fully grown from cast X onward."),
        new Term("Virulence",  "Triggers against a target with at least X Poison stacks."),
        new Term("Bargain",    "In a burst, spends X mana if available to return this skill to the end of its stack."),
        new Term("Overcharge", "Activates on Turn X and stays active for the rest of the encounter."),
        new Term("Chill",      "Each stack discounts an ice card by 1 MP when staged."),
        new Term("Debt",       "You can borrow up to X mana to stage this card. Mana regeneration repays the debt first."),
        // statuses
        new Term("Freeze",     "Stacks persist. At 3, blocks movement, attacks and casting for 3 seconds."),
        new Term("Combustion", "At 2 stacks, explodes for 50 damage and ignites the tile."),
        new Term("Conductive", "The next lightning skill hit adds 15 damage and electrifies the tile."),
        new Term("Gravity",    "Consumes the next attempt to move."),
        new Term("Regen",      "Consumes one stack every half second to restore HP."),
        new Term("Shield",     "Blocks one hit. Recasting keeps one charge. Status and panel damage bypass it."),
        new Term("Venom",      "Each cast consumes one stack for 6 damage, including basic attacks and each burst skill."),
        new Term("Frostbite",  "Each voluntary step or skill dash consumes one stack for 4 damage."),
        new Term("Poison",     "Ticks every second for 3 damage per stack, then loses a stack."),
        new Term("Burn",       "Consumes one stack per second for 5 damage. Halves healing while it lasts."),
        new Term("Stun",       "Blocks movement, basic attacks and skill casts."),
        new Term("Miasma",     "At turn end, deals 4 damage per distinct negative effect, including Miasma."),
        new Term("Sap",        "Each second one stack heals the caster for 15 HP and drains 1 MP if available."),
        new Term("Metabolize", "Consumes one stack each second to recover 1 mana, even at full mana.")
    );

    private static final Map<String, Term> BY_NAME = TERMS.stream()
        .collect(Collectors.toUnmodifiableMap(t -> t.name().toLowerCase(Locale.ROOT), Function.identity()));

    /** Whole-word, case-insensitive, longest name first; an optional trailing
     *  number ("Surge 3", "Overcharge 4") rides along inside the match. */
    private static final Pattern PATTERN = Pattern.compile(
        "(?i)\\b(" + TERMS.stream().map(Term::name)
            .sorted(Comparator.comparingInt(String::length).reversed())
            .map(Pattern::quote).collect(Collectors.joining("|"))
        + ")(?:[ \\t](\\d+(?:\\.\\d+)?)s?)?\\b");

    private Glossary() {}

    /** Plain text → markup with every term styled. Literal brackets are escaped first. */
    public static String markup(String plain) {
        String escaped = plain.replace("[", "[[").replace("{", "{{");
        return PATTERN.matcher(escaped).replaceAll(m ->
            Matcher.quoteReplacement(term(m).open() + m.group() + CLOSE));
    }

    /** Distinct terms the text mentions, in order of first appearance. */
    public static List<Term> termsIn(String plain) {
        return termsIn(plain, false);
    }

    /** Bind numeric keyword values only in an inspection of this particular card. */
    public static List<Term> inspect(String plain) {
        return termsIn(plain, true);
    }

    private static List<Term> termsIn(String plain, boolean bindValues) {
        Map<String, Term> found = new LinkedHashMap<>();
        Matcher m = PATTERN.matcher(plain);
        while (m.find()) {
            Term term = term(m);
            String amount = m.group(2);
            if (bindValues && amount != null) {
                term = new Term(term.name(), term.definition().replace("X", amount), term.open());
            }
            found.putIfAbsent(term.name(), term);
        }
        return List.copyOf(found.values());
    }

    private static Term term(MatchResult m) { return BY_NAME.get(m.group(1).toLowerCase(Locale.ROOT)); }

    /** Self-check: java -ea -cp core/build/classes/java/main com.silverignis.glossary.Glossary */
    public static void main(String[] args) {
        List<Term> t = termsIn("Surge 3: x. poison y");
        assert t.size() == 2 && t.get(0).name().equals("Surge") && t.get(1).name().equals("Poison") : t;
        assert markup("Surge 3: bolt").equals("[#ffd81d]Surge 3[ ]: bolt") : markup("Surge 3: bolt");
        assert markup("Overcharge 4: x").startsWith("[#ffd81d]Overcharge 4[ ]") : markup("Overcharge 4: x");
        assert termsIn("stunning saps").isEmpty();
        assert markup("[x] {y}").equals("[[x] {{y}");
        assert termsIn("Surge 3 then surge").size() == 1;
        assert termsIn("Hurl a fireball down the row.").isEmpty();
        boolean ea = false; assert ea = true;
        System.out.println(ea ? "ok" : "assertions disabled — run with -ea");
    }
}
