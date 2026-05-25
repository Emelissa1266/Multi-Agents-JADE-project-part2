package multicriteria;

import jade.core.Runtime;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;

/**
 * ============================================================
 *  Launcher — CAS 2 : Migration INTER-PLATFORM — PLATEFORME 2
 * ============================================================
 *
 * Démarrer ce launcher APRÈS Platform1Launcher.
 * PF1 doit être déjà en cours d'exécution.
 *
 * Cette plateforme est INDÉPENDANTE de PF1 — elle a son propre
 * Main-Container, son propre DF et AMS.
 */
public class Platform2Launcher {

    public static void main(String[] args) throws Exception {

        Runtime rt = Runtime.instance();
        rt.setCloseVM(true);

        // ── Plateforme 2 — Main Container INDÉPENDANT ──
        Profile p2 = new ProfileImpl();
        // Ajouter cette ligne dans les deux launchers, avant createMainContainer()
p2.setParameter(Profile.SERVICES,
    "jade.core.management.AgentManagement;" +
    "jade.core.messaging.Messaging;" +
    "jade.core.mobility.AgentMobility;" +
    "jade.core.event.Notification");
        p2.setParameter(Profile.MAIN_HOST, "localhost");
        p2.setParameter(Profile.MAIN_PORT, "2099");  // port différent de PF1
        p2.setParameter(Profile.PLATFORM_ID, "PF2");
        p2.setParameter(Profile.GUI, "true");
        // MTP HTTP sur un port différent
        p2.setParameter(Profile.MTPS,
            "jade.mtp.http.MessageTransportProtocol(http://localhost:7779/acc)");

        ContainerController pf2 = rt.createMainContainer(p2);
        System.out.println("✔ Plateforme PF2 démarrée (port 2099, MTP 7779)");

        Thread.sleep(500);

        // ── Sellers sur PF2 ──
        AgentController sellerC = pf2.createNewAgent(
            "SellerC", "multicriteria.SellerAgent",
            new Object[]{"420.0", "9.0", "8.0"}
        );
        AgentController sellerD = pf2.createNewAgent(
            "SellerD", "multicriteria.SellerAgent",
            new Object[]{"500.0", "10.0", "5.0"}
        );

        sellerC.start();
        sellerD.start();

        System.out.println("✔ PF2 prête avec SellerC et SellerD");
        System.out.println("► En attente de la migration de BuyerInterPF depuis PF1...\n");
    }
}
