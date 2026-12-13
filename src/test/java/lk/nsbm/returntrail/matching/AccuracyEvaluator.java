package lk.nsbm.returntrail.matching;

import lk.nsbm.returntrail.matching.dto.SimilarityRequest.Item;

import java.util.*;
import java.util.function.BiPredicate;


final class AccuracyEvaluator {
    record Pair(Item a, Item b, boolean same) {}

    static Item item(String name, String category, String description) {
        return new Item("r", name, category, description);
    }

    static final List<Pair> PAIRS = List.of(
        new Pair(item("black leather wallet", "PERSONAL_ITEMS", "has a student ID inside"),
                 item("dark leather billfold", "PERSONAL_ITEMS", "found near the library, contains an NSBM card"), true),
        new Pair(item("wireless headphones", "ELECTRONICS", "black over-ear, blue case"),
                 item("bluetooth headset", "ELECTRONICS", "dark over-ear headphones in a blue pouch"), true),
        new Pair(item("silver wristwatch", "PERSONAL_ITEMS", "metal strap"),
                 item("steel watch", "PERSONAL_ITEMS", "silver coloured analog watch"), true),
        new Pair(item("blue backpack", "PERSONAL_ITEMS", "laptop inside"),
                 item("navy rucksack", "PERSONAL_ITEMS", "school bag with a laptop in it"), true),
        new Pair(item("house keys", "PERSONAL_ITEMS", "three keys on a red keychain"),
                 item("key ring", "PERSONAL_ITEMS", "bunch of keys with a red tag"), true),
        new Pair(item("phone charger", "ELECTRONICS", "white USB-C cable and plug"),
                 item("USB-C charging adapter", "ELECTRONICS", "white charger brick with cable"), true),
        new Pair(item("red umbrella", "PERSONAL_ITEMS", "folding"),
                 item("compact umbrella", "PERSONAL_ITEMS", "red foldable umbrella"), true),
        new Pair(item("student ID card", "STUDENT_ID", "NSBM card with photo"),
                 item("university identity card", "STUDENT_ID", "NSBM student card"), true),
        new Pair(item("water bottle", "OTHER", "green steel bottle with stickers"),
                 item("metal flask", "OTHER", "green reusable bottle covered in stickers"), true),
        new Pair(item("camera lens", "ELECTRONICS", "Canon 50mm"),
                 item("DSLR lens", "ELECTRONICS", "50mm Canon prime lens"), true),

        new Pair(item("black leather wallet", "PERSONAL_ITEMS", "has a student ID inside"),
                 item("black phone case", "ELECTRONICS", "black silicone cover"), false),
        new Pair(item("wireless headphones", "ELECTRONICS", "black over-ear, blue case"),
                 item("wooden dining chair", "OTHER", "brown chair"), false),
        new Pair(item("silver wristwatch", "PERSONAL_ITEMS", "metal strap"),
                 item("silver bracelet", "PERSONAL_ITEMS", "thin chain bracelet"), false),
        new Pair(item("blue backpack", "PERSONAL_ITEMS", "laptop inside"),
                 item("blue lunch box", "OTHER", "plastic food container"), false),
        new Pair(item("house keys", "PERSONAL_ITEMS", "three keys on a red keychain"),
                 item("bicycle lock", "OTHER", "combination lock"), false),
        new Pair(item("phone charger", "ELECTRONICS", "white USB-C cable and plug"),
                 item("garden shovel", "OTHER", "metal spade"), false),
        new Pair(item("red umbrella", "PERSONAL_ITEMS", "folding"),
                 item("red raincoat", "CLOTHING", "hooded jacket"), false),
        new Pair(item("student ID card", "STUDENT_ID", "NSBM card with photo"),
                 item("bank debit card", "PERSONAL_ITEMS", "Visa card"), false),
        new Pair(item("water bottle", "OTHER", "green steel bottle with stickers"),
                 item("coffee mug", "OTHER", "white ceramic mug"), false),
        new Pair(item("camera lens", "ELECTRONICS", "Canon 50mm"),
                 item("reading glasses", "PERSONAL_ITEMS", "black frames"), false));

    static final BiPredicate<String, String> EXACT = String::equalsIgnoreCase;
    static final BiPredicate<String, String> CONTAINS = (a, b) -> {
        String x = a.toLowerCase(), y = b.toLowerCase();
        return x.contains(y) || y.contains(x);
    };


    static int textBaseline(BiPredicate<String, String> rule) {
        int correct = 0;
        for (var p : PAIRS) if (rule.test(p.a().itemName(), p.b().itemName()) == p.same()) correct++;
        return correct;
    }

    record Report(int exact, int contains, int bestCorrect, double bestThreshold,
                  double sameMin, double sameMean, double diffMax, double diffMean,
                  boolean separable, double floor, double ceiling) {
        @Override public String toString() {
            return String.format(Locale.ROOT, """
                    Accuracy on %d labelled pairs:
                      exact item-name match : %d/20
                      contains item-name    : %d/20
                      embedding cosine      : %d/20 (best threshold %.3f)
                    Cosine  same: min %.3f mean %.3f | different: max %.3f mean %.3f | separable: %s
                    Suggested SIMILARITY_FLOOR=%.2f SIMILARITY_CEILING=%.2f""",
                    PAIRS.size(), exact, contains, bestCorrect, bestThreshold,
                    sameMin, sameMean, diffMax, diffMean, separable, floor, ceiling);
        }
    }


    static Report evaluate(List<Double> cosines) {
        if (cosines.size() != PAIRS.size()) throw new IllegalArgumentException("one cosine per pair");
        var same = new ArrayList<Double>(); var diff = new ArrayList<Double>();
        for (int i = 0; i < PAIRS.size(); i++) (PAIRS.get(i).same() ? same : diff).add(cosines.get(i));

        // best threshold: predict "same" when cosine >= t; try every observed value as t
        int bestCorrect = -1; double bestT = 0;
        for (double t : new TreeSet<>(cosines)) {
            int correct = 0;
            for (int i = 0; i < PAIRS.size(); i++) if ((cosines.get(i) >= t) == PAIRS.get(i).same()) correct++;
            if (correct > bestCorrect) { bestCorrect = correct; bestT = t; }
        }
        double sameMin = Collections.min(same), sameMean = mean(same);
        double diffMax = Collections.max(diff), diffMean = mean(diff);
        boolean separable = diffMax < sameMin;
        // separable: every different pair scores 0, a typical same pair scores 100.
        // overlapping: fall back to the two group means.
        double floor = separable ? diffMax : diffMean;
        double ceiling = sameMean;
        return new Report(textBaseline(EXACT), textBaseline(CONTAINS), bestCorrect, bestT,
                sameMin, sameMean, diffMax, diffMean, separable, floor, ceiling);
    }

    private static double mean(List<Double> v) { return v.stream().mapToDouble(d -> d).average().orElse(0); }

    private AccuracyEvaluator() {}
}
