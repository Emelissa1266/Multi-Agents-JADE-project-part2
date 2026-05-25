package multicriteria;

import jade.core.Agent;
import jade.core.Location;
import jade.core.behaviours.*;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.core.AID;
import jade.wrapper.AgentContainer;

import java.util.*;

/**
 * ============================================================
 *  Agent Acheteur Mobile
 * ============================================================
 *
 * Cycle de vie :
 *  1. Container "Main-Container"   → Découverte DF
 *  2. Migration → "BuyersContainer" → Envoi des CFP + Collecte des offres
 *  3. Migration → "Main-Container"  → Évaluation multicritère + Décision
 *
 * Migration INTER-CONTAINER : même plateforme JADE, containers différents.
 * Migration INTER-PLATFORM  : voir InterPlatformBuyerAgent.java
 */
public class MobileBuyerAgent extends Agent {

    // ── État persistant à travers les migrations ──
    private List<AID>     sellers      = new ArrayList<>();
    private List<Product> receivedOffers = new ArrayList<>();
    private int           migrationStep  = 0;  // 0=discover, 1=collect, 2=decide

    // Containers cibles (noms JADE)
    private static final String CONTAINER_COLLECT = "BuyersContainer";
    private static final String CONTAINER_DECIDE  = "Main-Container";

    // ════════════════════════════════════════════
    //  setup() — première initialisation
    // ════════════════════════════════════════════
    @Override
    protected void setup() {
        System.out.println("\n╔══════════════════════════════════════╗");
        System.out.println("║  ACHETEUR MOBILE [" + getLocalName() + "] démarré");
        System.out.println("║  Container initial : " + here().getName());
        System.out.println("╚══════════════════════════════════════╝\n");

        // Lancer le cycle de vie mobile
        addBehaviour(new MobileLifeCycle());
    }

    // ════════════════════════════════════════════
    //  Hooks de mobilité
    // ════════════════════════════════════════════

    /**
     * Appelé AVANT chaque migration.
     * Sauvegarder l'état (JADE le sérialise automatiquement via les champs).
     */
    @Override
    protected void beforeMove() {
        System.out.println("\n[MOBILE] ── beforeMove() ──");
        System.out.println("[MOBILE] Je quitte : " + here().getName());
        System.out.println("[MOBILE] Étape courante : " + migrationStep);
        System.out.println("[MOBILE] Offres collectées : " + receivedOffers.size());
        System.out.println("[MOBILE] Vendeurs connus  : " + sellers.size());
    }

    /**
     * Appelé APRÈS chaque migration.
     * Reprendre l'activité sur le nouveau container.
     */
    @Override
    protected void afterMove() {
        System.out.println("\n[MOBILE] ── afterMove() ──");
        System.out.println("[MOBILE] Je suis arrivé dans : " + here().getName());
        System.out.println("[MOBILE] Reprise à l'étape : " + migrationStep);

        // Relancer le comportement sur le nouveau container
        addBehaviour(new MobileLifeCycle());
    }

    // ════════════════════════════════════════════
    //  Comportement principal : machine à états
    // ════════════════════════════════════════════
    private class MobileLifeCycle extends OneShotBehaviour {

        @Override
        public void action() {
            switch (migrationStep) {

                case 0:
                    // ─────────────────────────────────────────
                    //  ÉTAPE 0 : Découverte des vendeurs via DF
                    //  puis migration vers BuyersContainer
                    // ─────────────────────────────────────────
                    discoverSellers();
                    migrationStep = 1;

                    System.out.println("\n[MOBILE] Migration vers → " + CONTAINER_COLLECT);
                    doMove(getContainerLocation(CONTAINER_COLLECT));
                    break;

                case 1:
                    // ─────────────────────────────────────────
                    //  ÉTAPE 1 : Envoyer CFP + Collecter offres
                    //  (exécuté dans BuyersContainer)
                    // ─────────────────────────────────────────
                    sendCFPAndCollect();
                    migrationStep = 2;

                    System.out.println("\n[MOBILE] Migration vers → " + CONTAINER_DECIDE);
                    doMove(getContainerLocation(CONTAINER_DECIDE));
                    break;

                case 2:
                    // ─────────────────────────────────────────
                    //  ÉTAPE 2 : Évaluation multicritère + Décision
                    //  (exécuté dans Main-Container)
                    // ─────────────────────────────────────────
                    evaluateAndDecide();
                    break;

                default:
                    System.out.println("[MOBILE] Cycle terminé.");
                    doDelete();
            }
        }
    }

    // ════════════════════════════════════════════
    //  ÉTAPE 0 : Découverte DF
    // ════════════════════════════════════════════
    private void discoverSellers() {
        System.out.println("\n[ACHETEUR] ── Découverte des vendeurs (DF) ──");

        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("product-selling");
        template.addServices(sd);

        try {
            // Attendre que les vendeurs s'enregistrent
            Thread.sleep(1000);

            DFAgentDescription[] results = DFService.search(this, template);
            sellers.clear();

            for (DFAgentDescription dfd : results) {
                sellers.add(dfd.getName());
                System.out.println("[ACHETEUR] Vendeur trouvé : "
                    + dfd.getName().getLocalName());
            }

            System.out.println("[ACHETEUR] Total vendeurs : " + sellers.size());

        } catch (FIPAException | InterruptedException e) {
            System.err.println("[ACHETEUR] Erreur découverte DF : " + e.getMessage());
        }
    }

    // ════════════════════════════════════════════
    //  ÉTAPE 1 : Envoi CFP + Collecte offres
    // ════════════════════════════════════════════
    private void sendCFPAndCollect() {
        System.out.println("\n[ACHETEUR] ── Envoi des CFP ──");

        if (sellers.isEmpty()) {
            System.out.println("[ACHETEUR] Aucun vendeur trouvé !");
            return;
        }

        // Envoyer un CFP à tous les vendeurs
        ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
        cfp.setContent("REQUEST_OFFER");
        for (AID seller : sellers) {
            cfp.addReceiver(seller);
            System.out.println("[ACHETEUR] CFP envoyé à : " + seller.getLocalName());
        }
        send(cfp);

        // Collecter les réponses
        System.out.println("[ACHETEUR] Attente des offres...");
        receivedOffers.clear();
        int expected = sellers.size();
        int received = 0;
        long deadline = System.currentTimeMillis() + 10_000; // 10s timeout

        while (received < expected && System.currentTimeMillis() < deadline) {
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.PROPOSE);
            ACLMessage reply = receive(mt);

            if (reply != null) {
                String sellerName = reply.getSender().getLocalName();
                String content    = reply.getContent();
                Product offer = Product.fromACLContent(sellerName, content);
                receivedOffers.add(offer);
                System.out.println("[ACHETEUR] Offre reçue : " + offer);
                received++;
            } else {
                try { Thread.sleep(200); } catch (InterruptedException e) { break; }
            }
        }

        System.out.println("[ACHETEUR] " + receivedOffers.size()
            + "/" + expected + " offres collectées.");
    }

    // ════════════════════════════════════════════
    //  ÉTAPE 2 : Évaluation + Décision
    // ════════════════════════════════════════════
    private void evaluateAndDecide() {
        System.out.println("\n[ACHETEUR] ── Évaluation multicritère ──");

        if (receivedOffers.isEmpty()) {
            System.out.println("[ACHETEUR] Aucune offre à évaluer.");
            doDelete();
            return;
        }

        // Calculer les scores
        double[] scores = MultiCriteriaScorer.computeScores(receivedOffers);
        int bestIdx = MultiCriteriaScorer.bestOfferIndex(scores);
        Product bestOffer = receivedOffers.get(bestIdx);

        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║         RÉSULTAT DE L'ÉVALUATION     ║");
        System.out.println("╠══════════════════════════════════════╣");
        for (int i = 0; i < receivedOffers.size(); i++) {
            System.out.printf(java.util.Locale.US,
                "║  %s → Score: %.4f %s%n",
                receivedOffers.get(i).getSellerName(),
                scores[i],
                (i == bestIdx ? " ← MEILLEURE OFFRE" : ""));
        }
        System.out.println("╠══════════════════════════════════════╣");
        System.out.println("║  DÉCISION : " + bestOffer.getSellerName());
        System.out.println("╚══════════════════════════════════════╝\n");

        // Envoyer ACCEPT au meilleur
        AID bestSeller = sellers.get(bestIdx);
        ACLMessage accept = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
        accept.addReceiver(bestSeller);
        accept.setContent("ACCEPTED:" + bestOffer.toACLContent());
        send(accept);
        System.out.println("[ACHETEUR] ACCEPT_PROPOSAL → " + bestSeller.getLocalName());

        // Envoyer REJECT aux autres
        for (int i = 0; i < sellers.size(); i++) {
            if (i != bestIdx) {
                ACLMessage reject = new ACLMessage(ACLMessage.REJECT_PROPOSAL);
                reject.addReceiver(sellers.get(i));
                reject.setContent("REJECTED");
                send(reject);
                System.out.println("[ACHETEUR] REJECT_PROPOSAL → "
                    + sellers.get(i).getLocalName());
            }
        }

        doDelete();
    }

    // ════════════════════════════════════════════
    //  Utilitaire : obtenir la Location d'un container
    // ════════════════════════════════════════════
    private Location getContainerLocation(String containerName) {
        try {
            jade.core.ContainerID cid = new jade.core.ContainerID(containerName, null);
            return cid;
        } catch (Exception e) {
            System.err.println("[MOBILE] Erreur location : " + e.getMessage());
            return null;
        }
    }

    @Override
    protected void takeDown() {
        System.out.println("[ACHETEUR " + getLocalName() + "] Agent terminé.");
    }
}
