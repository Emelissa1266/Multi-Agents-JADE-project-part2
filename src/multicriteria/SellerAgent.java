package multicriteria;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.Locale;

/**
 * Agent Vendeur.
 * S'enregistre au DF sous le service "product-selling".
 * Répond aux CFP avec une offre (prix, qualité, livraison).
 *
 * Arguments (passés au démarrage) :
 *   args[0] = prix          (ex: 450.0)
 *   args[1] = qualité       (ex: 8.5)
 *   args[2] = coût livraison(ex: 15.0)
 */
public class SellerAgent extends Agent {

    private double price;
    private double quality;
    private double deliveryCost;

    @Override
    protected void setup() {
        Object[] args = getArguments();
        if (args != null && args.length >= 3) {
            price        = Double.parseDouble(args[0].toString());
            quality      = Double.parseDouble(args[1].toString());
            deliveryCost = Double.parseDouble(args[2].toString());
        } else {
            // Valeurs par défaut
            price = 500; quality = 7.0; deliveryCost = 20;
        }

        System.out.printf(Locale.US,
            "[VENDEUR %s] Démarré — Prix=%.2f€ | Qualité=%.1f | Livraison=%.2f€%n",
            getLocalName(), price, quality, deliveryCost);

        // ── Enregistrement au Directory Facilitator ──
        registerToDF();

        // ── Comportement : répondre aux CFP ──
        addBehaviour(new RespondToCFP());
    }

    // ────────────────────────────────────────────
    //  Enregistrement au DF
    // ────────────────────────────────────────────
    private void registerToDF() {
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());

        ServiceDescription sd = new ServiceDescription();
        sd.setType("product-selling");
        sd.setName("product-offer");
        dfd.addServices(sd);

        try {
            DFService.register(this, dfd);
            System.out.println("[VENDEUR " + getLocalName() + "] Enregistré au DF ✔");
        } catch (FIPAException e) {
            System.err.println("[VENDEUR " + getLocalName() + "] Erreur DF : " + e.getMessage());
        }
    }

    // ────────────────────────────────────────────
    //  Comportement : écouter et répondre aux CFP
    // ────────────────────────────────────────────
    private class RespondToCFP extends CyclicBehaviour {

        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
            ACLMessage cfp = receive(mt);

            if (cfp != null) {
                System.out.println("[VENDEUR " + getLocalName()
                    + "] CFP reçu de " + cfp.getSender().getLocalName());

                // Construire l'offre
                Product offer = new Product(
                    getLocalName(), price, quality, deliveryCost
                );

                ACLMessage reply = cfp.createReply();
                reply.setPerformative(ACLMessage.PROPOSE);
                reply.setContent(offer.toACLContent());
                send(reply);

                System.out.printf(Locale.US,
                    "[VENDEUR %s] Offre envoyée : %s%n",
                    getLocalName(), offer);

            } else {
                // Écouter aussi les ACCEPT / REJECT
                MessageTemplate mtDecision = MessageTemplate.or(
                    MessageTemplate.MatchPerformative(ACLMessage.ACCEPT_PROPOSAL),
                    MessageTemplate.MatchPerformative(ACLMessage.REJECT_PROPOSAL)
                );
                ACLMessage decision = receive(mtDecision);

                if (decision != null) {
                    if (decision.getPerformative() == ACLMessage.ACCEPT_PROPOSAL) {
                        System.out.println("\n🏆 [VENDEUR " + getLocalName()
                            + "] Mon offre a été ACCEPTÉE !");
                    } else {
                        System.out.println("[VENDEUR " + getLocalName()
                            + "] Mon offre a été rejetée.");
                    }
                } else {
                    block(300);
                }
            }
        }
    }

    @Override
    protected void takeDown() {
        // Se désenregistrer du DF
        try {
            DFService.deregister(this);
        } catch (FIPAException e) { /* ignorer */ }
        System.out.println("[VENDEUR " + getLocalName() + "] Terminé.");
    }
}
