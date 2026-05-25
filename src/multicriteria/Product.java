package multicriteria;

import java.io.Serializable;

/**
 * Représente une offre produit d'un vendeur.
 * Contient les critères : prix, qualité, coût de livraison.
 * Implémente Serializable pour la migration mobile.
 */
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    private String sellerName;
    private double price;          // à MINIMISER
    private double quality;        // à MAXIMISER  (0-10)
    private double deliveryCost;   // à MINIMISER

    public Product(String sellerName, double price, double quality, double deliveryCost) {
        this.sellerName   = sellerName;
        this.price        = price;
        this.quality      = quality;
        this.deliveryCost = deliveryCost;
    }

    // ---- Getters ----
    public String getSellerName()   { return sellerName; }
    public double getPrice()        { return price; }
    public double getQuality()      { return quality; }
    public double getDeliveryCost() { return deliveryCost; }

    /**
     * Sérialisation en chaîne pour les messages ACL.
     * Format : "price:quality:deliveryCost"
     */
    public String toACLContent() {
        return String.format(java.util.Locale.US,
            "%.2f:%.2f:%.2f", price, quality, deliveryCost);
    }

    /**
     * Désérialisation depuis un message ACL.
     */
    public static Product fromACLContent(String sellerName, String content) {
        String[] parts = content.split(":");
        double price        = Double.parseDouble(parts[0]);
        double quality      = Double.parseDouble(parts[1]);
        double deliveryCost = Double.parseDouble(parts[2]);
        return new Product(sellerName, price, quality, deliveryCost);
    }

    @Override
    public String toString() {
        return String.format(java.util.Locale.US,
            "[%s] Prix=%.2f€ | Qualité=%.1f/10 | Livraison=%.2f€",
            sellerName, price, quality, deliveryCost);
    }
}
