package multicriteria;

import jade.core.Runtime;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;

/**
 * ============================================================
 *  Launcher — CAS 2 : Migration INTER-PLATFORM — PLATEFORME 1
 * ============================================================
 *
 * Démarrer ce launcher EN PREMIER.
 * Puis démarrer Platform2Launcher.java sur la même machine ou une autre.
 *
 * COMMANDES ÉQUIVALENTES EN LIGNE :
 * ────────────────────────────────────────────────────────────
 *  # Plateforme 1 (ce launcher)
 *  java -cp "bin;lib/jade.jar" jade.Boot
 *       -gui
 *       -port 11099
 *       -name PF1
 *       -mtp jade.mtp.http.MessageTransportProtocol(http://localhost:7778/acc)
 *       SellerA:multicriteria.SellerAgent(450.0;8.5;12.0)
 *       SellerB:multicriteria.SellerAgent(380.0;6.0;25.0)
 *       BuyerInterPF:multicriteria.InterPlatformBuyerAgent
 *
 *  # Plateforme 2
 *  java -cp "bin;lib/jade.jar" jade.Boot
 *       -gui
 *       -port 2099
 *       -name PF2
 *       -mtp jade.mtp.http.MessageTransportProtocol(http://localhost:7779/acc)
 *       SellerC:multicriteria.SellerAgent(420.0;9.0;8.0)
 *       SellerD:multicriteria.SellerAgent(500.0;10.0;5.0)
 * ────────────────────────────────────────────────────────────
 */

public class Platform1Launcher {

    public static void main(String[] args) throws Exception {

        Runtime rt = Runtime.instance();
        rt.setCloseVM(true);

        // ── Plateforme 1 — Main Container ──
        Profile p1 = new ProfileImpl();
        // Ajouter cette ligne dans les deux launchers, avant createMainContainer()
p1.setParameter(Profile.SERVICES,
    "jade.core.management.AgentManagement;" +
    "jade.core.messaging.Messaging;" +
    "jade.core.mobility.AgentMobility;" +
    "jade.core.event.Notification");
        p1.setParameter(Profile.MAIN_HOST, "localhost");
        p1.setParameter(Profile.MAIN_PORT, "11099");
        p1.setParameter(Profile.PLATFORM_ID, "PF1");
        p1.setParameter(Profile.GUI, "true");
        // MTP HTTP pour communication inter-platform
        p1.setParameter(Profile.MTPS,
            "jade.mtp.http.MessageTransportProtocol(http://localhost:7778/acc)");

        ContainerController pf1 = rt.createMainContainer(p1);
        System.out.println("✔ Plateforme PF1 démarrée (port 11099, MTP 7778)");

        Thread.sleep(500);

        // ── Sellers sur PF1 ──
        AgentController sellerA = pf1.createNewAgent(
            "SellerA", "multicriteria.SellerAgent",
            new Object[]{"450.0", "8.5", "12.0"}
        );
        AgentController sellerB = pf1.createNewAgent(
            "SellerB", "multicriteria.SellerAgent",
            new Object[]{"380.0", "6.0", "25.0"}
        );

        sellerA.start();
        sellerB.start();

        Thread.sleep(1500);

        // ── Acheteur inter-platform sur PF1 ──
        AgentController buyer = pf1.createNewAgent(
            "BuyerInterPF", "multicriteria.InterPlatformBuyerAgent",
            null
        );
        buyer.start();

        System.out.println("✔ PF1 prêt — démarrez maintenant Platform2Launcher");
        System.out.println("► L'acheteur migrera : PF1 → PF2 → PF1\n");
    }
    
}
