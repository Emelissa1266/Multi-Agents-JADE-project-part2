package multicriteria;

import java.util.List;
import java.util.Locale;

/**
 * ============================================================
 *  FORMULE MULTICRITÈRE — Weighted Normalized Scoring (WNS)
 * ============================================================
 *
 * PRINCIPE GÉNÉRAL
 * ─────────────────
 * Pour N critères Ci(x) avec poids Pi(x) et direction Di ∈ {MIN, MAX} :
 *
 *   f(x) = Σ [ Pi * Ni(x) ]
 *
 * où Ni(x) est la valeur normalisée du critère i pour l'offre x.
 *
 * NORMALISATION (Min-Max)
 * ───────────────────────
 * • Critère à MAXIMISER :  Ni(x) = (Ci(x) - min_i) / (max_i - min_i)
 * • Critère à MINIMISER :  Ni(x) = (max_i - Ci(x)) / (max_i - min_i)
 *
 * → Ni(x) ∈ [0, 1] ; 1 = meilleure valeur possible, 0 = pire
 *
 * SCORE FINAL
 * ───────────
 *   f(x) ∈ [0, 1]
 *   La meilleure offre est celle avec le score f(x) le plus élevé.
 *
 * POIDS (doivent sommer à 1)
 *   W_price    = 0.5   (le prix compte pour 50%)
 *   W_quality  = 0.3   (qualité 30%)
 *   W_delivery = 0.2   (livraison 20%)
 */
public class MultiCriteriaScorer {

    // ── Poids des critères (somme = 1.0) ──
    private static final double W_PRICE    = 0.5;
    private static final double W_QUALITY  = 0.3;
    private static final double W_DELIVERY = 0.2;

    /**
     * Calcule le score f(x) pour chaque offre.
     * Retourne un tableau de scores dans le même ordre que la liste.
     *
     * @param offers liste des offres reçues
     * @return scores normalisés [0, 1]
     */
    public static double[] computeScores(List<Product> offers) {
        int n = offers.size();
        if (n == 0) return new double[0];

        // ── Étape 1 : Trouver min et max de chaque critère ──
        double minPrice    = Double.MAX_VALUE, maxPrice    = Double.MIN_VALUE;
        double minQuality  = Double.MAX_VALUE, maxQuality  = Double.MIN_VALUE;
        double minDelivery = Double.MAX_VALUE, maxDelivery = Double.MIN_VALUE;

        for (Product p : offers) {
            minPrice    = Math.min(minPrice,    p.getPrice());
            maxPrice    = Math.max(maxPrice,    p.getPrice());
            minQuality  = Math.min(minQuality,  p.getQuality());
            maxQuality  = Math.max(maxQuality,  p.getQuality());
            minDelivery = Math.min(minDelivery, p.getDeliveryCost());
            maxDelivery = Math.max(maxDelivery, p.getDeliveryCost());
        }

        System.out.println("\n─────────────────────────────────────────");
        System.out.println("  CALCUL MULTICRITÈRE — Étapes détaillées");
        System.out.println("─────────────────────────────────────────");
        System.out.printf(Locale.US, "  Prix     : min=%.2f  max=%.2f%n", minPrice, maxPrice);
        System.out.printf(Locale.US, "  Qualité  : min=%.1f   max=%.1f%n", minQuality, maxQuality);
        System.out.printf(Locale.US, "  Livraison: min=%.2f  max=%.2f%n", minDelivery, maxDelivery);
        System.out.println();

        double[] scores = new double[n];

        for (int i = 0; i < n; i++) {
            Product p = offers.get(i);

            // ── Étape 2 : Normalisation Min-Max ──

            // Prix → MINIMISER : N = (max - val) / (max - min)
            double nPrice = normalize(p.getPrice(), minPrice, maxPrice, false);

            // Qualité → MAXIMISER : N = (val - min) / (max - min)
            double nQuality = normalize(p.getQuality(), minQuality, maxQuality, true);

            // Livraison → MINIMISER
            double nDelivery = normalize(p.getDeliveryCost(), minDelivery, maxDelivery, false);

            // ── Étape 3 : Score pondéré ──
            double score = W_PRICE * nPrice
                         + W_QUALITY * nQuality
                         + W_DELIVERY * nDelivery;

            scores[i] = score;

            System.out.printf(Locale.US,
                "  %-12s | N_prix=%.3f | N_qualité=%.3f | N_livraison=%.3f | Score=%.4f%n",
                p.getSellerName(), nPrice, nQuality, nDelivery, score);
        }

        System.out.println("─────────────────────────────────────────\n");
        return scores;
    }

    /**
     * Normalisation Min-Max.
     * @param value   valeur brute du critère
     * @param min     minimum observé dans les offres
     * @param max     maximum observé dans les offres
     * @param maximize true si le critère doit être maximisé
     * @return valeur normalisée ∈ [0, 1]
     */
    private static double normalize(double value, double min, double max, boolean maximize) {
        if (max == min) return 1.0; // tous identiques → score neutre
        if (maximize) {
            return (value - min) / (max - min);
        } else {
            return (max - value) / (max - min);
        }
    }

    /**
     * Retourne l'index de la meilleure offre (score le plus élevé).
     */
    public static int bestOfferIndex(double[] scores) {
        int best = 0;
        for (int i = 1; i < scores.length; i++) {
            if (scores[i] > scores[best]) best = i;
        }
        return best;
    }
}
