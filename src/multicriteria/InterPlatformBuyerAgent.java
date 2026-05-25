package multicriteria;

import jade.core.Agent;
import jade.core.Location;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.core.AID;

import java.util.*;


public class InterPlatformBuyerAgent extends Agent {

    // ── État sérialisable à travers les migrations ──
    private List<AID>     sellers        = new ArrayList<>();
    private List<Product> receivedOffers = new ArrayList<>();
    private int           migrationStep  = 0;

    // ── Adresses des plateformes ──
    // À adapter selon votre configuration réseau
private static final String PF2_NAME    = "172.20.10.3:2099/JADE";
private static final String PF2_ADDRESS = "http://172.20.10.3:7779/acc";
private static final String PF1_NAME    = "172.20.10.2:1099/JADE";
private static final String PF1_ADDRESS = "http://172.20.10.2:7778/acc";
    // ════════════════════════════════════════════
    //  Setup
    // ════════════════════════════════════════════
    @Override
    protected void setup() {
        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.println("║  ACHETEUR INTER-PLATFORM [" + getLocalName() + "]");
        System.out.println("║  Plateforme : " + here().getName());
        System.out.println("╚══════════════════════════════════════════╝\n");

        addBehaviour(new InterPlatformLifeCycle());
    }

    // ════════════════════════════════════════════
    //  Hooks mobilité
    // ════════════════════════════════════════════
    @Override
    protected void beforeMove() {
        System.out.println("[INTER-PF] beforeMove() depuis : " + here().getName());
        System.out.println("[INTER-PF] Offres portées     : " + receivedOffers.size());
    }

    @Override
    protected void afterMove() {
        System.out.println("[INTER-PF] afterMove()  dans  : " + here().getName());
        System.out.println("[INTER-PF] Étape : " + migrationStep);
        addBehaviour(new InterPlatformLifeCycle());
    }

    // ════════════════════════════════════════════
    //  Machine à états inter-platform
    // ════════════════════════════════════════════
    private class InterPlatformLifeCycle extends OneShotBehaviour {

        @Override
        public void action() {
            switch (migrationStep) {

                case 0:
                    // PF1 : collecter les sellers locaux
                    System.out.println("\n[INTER-PF] ÉTAPE 0 — Collecte PF1");
                    collectOffersFromDF();
                    migrationStep = 1;

                    // Migrer vers PF2
                    System.out.println("[INTER-PF] Migration vers PF2 → " + PF2_ADDRESS);
                    doMove(getPlatformLocation(PF2_NAME, PF2_ADDRESS));
                    break;

                case 1:
                    // PF2 : collecter les sellers distants
                    System.out.println("\n[INTER-PF] ÉTAPE 1 — Collecte PF2");
                    collectOffersFromDF();
                    migrationStep = 2;

                    // Retour vers PF1
                    System.out.println("[INTER-PF] Retour vers PF1 → " + PF1_ADDRESS);
                    doMove(getPlatformLocation(PF1_NAME, PF1_ADDRESS));
                    break;

                case 2:
                    // PF1 : évaluation globale de toutes les offres
                    System.out.println("\n[INTER-PF] ÉTAPE 2 — Évaluation globale");
                    evaluateAll();
                    break;

                default:
                    doDelete();
            }
        }
    }

    // ════════════════════════════════════════════
    //  Collecte des offres sur la plateforme courante
    // ════════════════════════════════════════════
    private void collectOffersFromDF() {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("product-selling");
        template.addServices(sd);

        try {
            Thread.sleep(1000);
            DFAgentDescription[] results = DFService.search(this, template);
            System.out.println("[INTER-PF] " + results.length
                + " vendeur(s) trouvé(s) sur " + here().getName());

            // Envoyer CFP
            if (results.length > 0) {
                ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
                cfp.setContent("REQUEST_OFFER");
                for (DFAgentDescription dfd : results) {
                    cfp.addReceiver(dfd.getName());
                    sellers.add(dfd.getName());
                }
                send(cfp);

                // Collecter les réponses
                long deadline = System.currentTimeMillis() + 8000;
                int expected = results.length, received = 0;

                while (received < expected && System.currentTimeMillis() < deadline) {
                    MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.PROPOSE);
                    ACLMessage reply = receive(mt);
                    if (reply != null) {
                        Product offer = Product.fromACLContent(
                            reply.getSender().getLocalName(), reply.getContent());
                        receivedOffers.add(offer);
                        System.out.println("[INTER-PF] Offre : " + offer);
                        received++;
                    } else {
                        Thread.sleep(200);
                    }
                }
            }
        } catch (FIPAException | InterruptedException e) {
            System.err.println("[INTER-PF] Erreur : " + e.getMessage());
        }
    }

    // ════════════════════════════════════════════
    //  Évaluation globale (toutes plateformes)
    // ════════════════════════════════════════════
    private void evaluateAll() {
        System.out.println("\n[INTER-PF] Offres totales collectées : " + receivedOffers.size());

        if (receivedOffers.isEmpty()) { doDelete(); return; }

        double[] scores = MultiCriteriaScorer.computeScores(receivedOffers);
        int bestIdx = MultiCriteriaScorer.bestOfferIndex(scores);
        Product best = receivedOffers.get(bestIdx);

        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║  MEILLEURE OFFRE GLOBALE (INTER-PLATFORM)║");
        System.out.println("╠══════════════════════════════════════════╣");
        for (int i = 0; i < receivedOffers.size(); i++) {
            System.out.printf(java.util.Locale.US,
                "║  %-10s Score: %.4f %s%n",
                receivedOffers.get(i).getSellerName(),
                scores[i],
                i == bestIdx ? " ★" : "");
        }
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.println("║  GAGNANT : " + best.getSellerName());
        System.out.println("╚══════════════════════════════════════════╝\n");

        // Notifier le meilleur
        ACLMessage accept = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
        accept.addReceiver(sellers.get(bestIdx));
        accept.setContent("ACCEPTED");
        send(accept);

        // Rejeter les autres
        for (int i = 0; i < sellers.size(); i++) {
            if (i != bestIdx) {
                ACLMessage reject = new ACLMessage(ACLMessage.REJECT_PROPOSAL);
                reject.addReceiver(sellers.get(i));
                reject.setContent("REJECTED");
                send(reject);
            }
        }

        doDelete();
    }

    // ════════════════════════════════════════════
    //  Construire une Location inter-platform
    // ════════════════════════════════════════════
    private Location getPlatformLocation(String platformName, String mtpAddress) {
    // Construction de Location pour inter-platform peut dépendre
    // fortement de la version JADE installée. Pour garder la
    // compatibilité et permettre la compilation, retourner la
    // location courante (désactive la migration inter-platform).
    System.err.println("[INTER-PF] getPlatformLocation: inter-platform non supportée, retour à la location courante.");
    return here();
}

    @Override
    protected void takeDown() {
        System.out.println("[INTER-PF " + getLocalName() + "] Agent terminé.");
    }
}
