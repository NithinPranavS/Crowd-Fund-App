import java.util.*;
class User {
    protected int userId;
    protected String name;
    protected String email;
    protected String role;
    protected double wallet;

    public User(int userId, String name, String email, String role, double wallet) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.role = role;
        this.wallet = wallet;
    }
    public int getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public double getWallet() { return wallet; }

    public void addFunds(double amount) { this.wallet += amount; }
    public boolean deductFunds(double amount) {
        if (amount <= wallet) {
            wallet -= amount;
            return true;
        }
        return false;
    }

    public String toString() {
        return name + " (" + role + ") | Wallet: " + wallet;
    }
}
class Creator extends User {
    private List<Campaign> myCampaigns = new ArrayList<>();

    public Creator(int userId, String name, String email, double wallet) {
        super(userId, name, email, "Creator", wallet);
    }

    public void addCampaign(Campaign c) {
        myCampaigns.add(c);
    }

    public List<Campaign> getMyCampaigns() {
        return myCampaigns;
    }
}
class VIPBacker extends User {
    private double discountRate = 0.1; 

    public VIPBacker(int userId, String name, String email, double wallet) {
        super(userId, name, email, "Backer", wallet);
    }

    public double applyDiscount(double amount) {
        return amount * (1 - discountRate);
    }
}
class Pledge {
    private int pledgeId;
    private User backer;
    private double amount;
    private String rewardTier;
    private Date date;

    public Pledge(int pledgeId, User backer, double amount, String rewardTier) {
        this.pledgeId = pledgeId;
        this.backer = backer;
        this.amount = amount;
        this.rewardTier = rewardTier;
        this.date = new Date();
    }

    public int getPledgeId() { return pledgeId; }
    public User getBacker() { return backer; }
    public double getAmount() { return amount; }
    public String getRewardTier() { return rewardTier; }
    public Date getDate() { return date; }

    public String toString() {
        return "Pledge#" + pledgeId + " | Backer: " + backer.getName() + " | Amount: " + amount;
    }
}
class Campaign {
    protected int campaignId;
    protected String title;
    protected double goalAmount;
    protected Date deadline;
    protected String status; 
    protected List<Pledge> pledges;

    public Campaign(int campaignId, String title, double goalAmount, Date deadline) {
        this.campaignId = campaignId;
        this.title = title;
        this.goalAmount = goalAmount;
        this.deadline = deadline;
        this.status = "Active";
        this.pledges = new ArrayList<>();
    }

    public int getCampaignId() { return campaignId; }
    public String getTitle() { return title; }
    public double getGoalAmount() { return goalAmount; }
    public String getStatus() { return status; }
    public List<Pledge> getPledges() { return pledges; }

    public void addPledge(Pledge pledge) {
        pledges.add(pledge);
    }
    public void addPledge(User backer, double amount) {
        addPledge(new Pledge(pledges.size()+1, backer, amount, "Standard"));
    }

    public void addPledge(User backer, double amount, String rewardTier) {
        addPledge(new Pledge(pledges.size()+1, backer, amount, rewardTier));
    }

    public double getTotalFunds() {
        return pledges.stream().mapToDouble(Pledge::getAmount).sum();
    }

    public double progress() {
        return (getTotalFunds() / goalAmount) * 100.0;
    }
    public boolean settle() {
        if (getTotalFunds() >= goalAmount) {
            status = "Funded";
            return true;
        } else {
            status = "Failed";
            return false;
        }
    }

    public String toString() {
        return "Campaign#" + campaignId + " [" + title + "] | Goal: " + goalAmount +
               " | Raised: " + getTotalFunds() + " | Status: " + status;
    }
}
class FlexibleCampaign extends Campaign {
    public FlexibleCampaign(int campaignId, String title, double goalAmount, Date deadline) {
        super(campaignId, title, goalAmount, deadline);
    }

    @Override
    public boolean settle() {
        status = "Funded";
        return true;
    }
}
class FundingService {
    private List<User> users = new ArrayList<>();
    private List<Campaign> campaigns = new ArrayList<>();

    public void registerUser(User user) {
        users.add(user);
    }

    public Campaign createCampaign(Creator creator, String title, double goalAmount, Date deadline, boolean flexible) {
        Campaign c = flexible
                ? new FlexibleCampaign(campaigns.size()+1, title, goalAmount, deadline)
                : new Campaign(campaigns.size()+1, title, goalAmount, deadline);
        campaigns.add(c);
        creator.addCampaign(c);
        return c;
    }

    public boolean addPledge(User backer, Campaign campaign, double amount) {
        if (backer.deductFunds(amount)) {
            campaign.addPledge(backer, amount);
            return true;
        }
        return false;
    }

    public void settleCampaign(Campaign c, Creator creator) {
        boolean success = c.settle();
        if (success) {
            creator.addFunds(c.getTotalFunds());
        } else {
            for (Pledge p : c.getPledges()) {
                p.getBacker().addFunds(p.getAmount());
            }
        }
    }

    public void topCampaigns() {
        campaigns.stream()
                .sorted((a,b)->Double.compare(b.getTotalFunds(), a.getTotalFunds()))
                .limit(3)
                .forEach(System.out::println);
    }

    public void backerReport(User backer) {
        System.out.println("Report for " + backer.getName());
        for (Campaign c : campaigns) {
            for (Pledge p : c.getPledges()) {
                if (p.getBacker().equals(backer)) {
                    System.out.println(" -> " + c.getTitle() + " : " + p.getAmount());
                }
            }
        }
    }
}
public class CrowdfundAppMain {
    public static void main(String[] args) {
        FundingService service = new FundingService();
        Creator alice = new Creator(1, "Alice", "alice@mail.com", 1000);
        User bob = new User(2, "Bob", "bob@mail.com", "Backer", 500);
        VIPBacker charlie = new VIPBacker(3, "Charlie", "charlie@mail.com", 800);
        service.registerUser(alice);
        service.registerUser(bob);
        service.registerUser(charlie);
        Campaign c1 = service.createCampaign(alice, "SmartWatch", 700, new Date(), false);
        Campaign c2 = service.createCampaign(alice, "EcoBottle", 300, new Date(), true);
        service.addPledge(bob, c1, 200);
        service.addPledge(charlie, c1, charlie.applyDiscount(600));
        service.addPledge(bob, c2, 100);
        System.out.println(c1);
        System.out.println("Progress: " + c1.progress() + "%");
        System.out.println(c2);
        System.out.println("Progress: " + c2.progress() + "%");
        service.settleCampaign(c1, alice);
        service.settleCampaign(c2, alice);
        System.out.println("After Settlement:");
        System.out.println(c1);
        System.out.println(c2);
        System.out.println("Alice Wallet: " + alice.getWallet());
        System.out.println("\nTop Campaigns:");
        service.topCampaigns();
        System.out.println("\nBacker Reports:");
        service.backerReport(bob);
        service.backerReport(charlie);
    }
}
