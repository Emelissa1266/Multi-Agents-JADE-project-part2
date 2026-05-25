package multicriteria;

import jade.core.Runtime;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;

public class InterContainerLauncher {

    public static void main(String[] args) throws Exception {

        Runtime rt = Runtime.instance();
        rt.setCloseVM(true);

        // ── Main Container ──
        Profile mainProfile = new ProfileImpl();
        mainProfile.setParameter(Profile.MAIN_HOST, "localhost");
        mainProfile.setParameter(Profile.MAIN_PORT, "11099");
        mainProfile.setParameter(Profile.GUI, "true");

        ContainerController mainContainer = rt.createMainContainer(mainProfile);
        System.out.println("✔ Main-Container démarré");

        // ── Container fils (BuyersContainer) ──
        Profile buyersProfile = new ProfileImpl();
        buyersProfile.setParameter(Profile.MAIN_HOST, "localhost");
        buyersProfile.setParameter(Profile.MAIN_PORT, "11099");
        buyersProfile.setParameter(Profile.CONTAINER_NAME, "BuyersContainer");

        ContainerController buyersContainer = rt.createAgentContainer(buyersProfile);
        System.out.println("✔ BuyersContainer démarré");

        Thread.sleep(500);

        // ── Créer les Sellers dans Main-Container ──
        // args : prix, qualité, livraison
        AgentController sellerA = mainContainer.createNewAgent(
            "SellerA", "multicriteria.SellerAgent",
            new Object[]{"450.0", "8.5", "12.0"}
        );
        AgentController sellerB = mainContainer.createNewAgent(
            "SellerB", "multicriteria.SellerAgent",
            new Object[]{"380.0", "6.0", "25.0"}
        );

        // ── Créer un Seller dans BuyersContainer ──
        AgentController sellerC = buyersContainer.createNewAgent(
            "SellerC", "multicriteria.SellerAgent",
            new Object[]{"420.0", "9.0", "8.0"}
        );

        // Démarrer les vendeurs
        sellerA.start();
        sellerB.start();
        sellerC.start();

        // Laisser le temps aux vendeurs de s'enregistrer au DF
        Thread.sleep(1500);

        // ── Créer l'acheteur mobile dans Main-Container ──
        AgentController buyer = mainContainer.createNewAgent(
            "BuyerMobile", "multicriteria.MobileBuyerAgent",
            null
        );
        buyer.start();

        System.out.println("\n✔ Tous les agents démarrés");
        System.out.println("► L'acheteur va migrer : Main → BuyersContainer → Main\n");
    }
}
