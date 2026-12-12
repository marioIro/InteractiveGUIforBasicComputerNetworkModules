import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final JPanel sidebarPanel = new JPanel();
    private final List<JButton> navButtons = new ArrayList<>();

    public MainFrame() {
        setTitle("C36 - Semi-Complete Course Protocol Suite Demonstrator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1150, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setBackground(new Color(30, 35, 45));
        sidebarPanel.setBorder(new EmptyBorder(15, 10, 15, 10));
        sidebarPanel.setPreferredSize(new Dimension(250, getHeight()));

        JLabel logoLabel = new JLabel("<html><b style='color:white; font-size:14px;'>Protocol Suite</b><br><span style='color:#9aa5b1; font-size:10px;'>Course Demonstrator (W1-W7)</span></html>");
        logoLabel.setBorder(new EmptyBorder(0, 5, 20, 5));
        sidebarPanel.add(logoLabel);

        // Modulele (restul au placeholder momentan si le inlocuim pe rand)
        registerModule(new DelayModule());
        registerModule(new EncapsulationModule());
        registerModule(new HttpModule());
        registerModule(new HttpsSecurityModule());
        registerModule(new DnsModule());
        registerModule(new SmtpModule());
        registerModule(new TcpStateModule());
        registerModule(new SocketPlaygroundModule());
        registerModule(new QuizModule());

        add(sidebarPanel, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        if (!navButtons.isEmpty()) {
            navButtons.get(0).doClick();
        }
    }

    private void registerModule(CourseModule module) {
        String key = module.getWeekCode();
        contentPanel.add(module.getPanel(), key);

        JButton btn = new JButton(key + " · " + module.getTitle());
        btn.setMaximumSize(new Dimension(230, 40));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setFocusPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBackground(new Color(45, 52, 66));
        btn.setForeground(Color.WHITE);
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btn.addActionListener(e -> {
            cardLayout.show(contentPanel, key);
            for (JButton b : navButtons) {
                b.setBackground(b == btn ? new Color(59, 130, 246) : new Color(45, 52, 66));
            }
        });

        navButtons.add(btn);
        sidebarPanel.add(btn);
        sidebarPanel.add(Box.createRigidArea(new Dimension(0, 6)));
    }

    private CourseModule createPlaceholder(String code, String title) {
        return new CourseModule() {
            @Override public String getTitle() { return title; }
            @Override public String getWeekCode() { return code; }
            @Override public JPanel getPanel() {
                JPanel p = new JPanel(new GridBagLayout());
                JLabel lbl = new JLabel(code + " - " + title + " (In development)");
                lbl.setFont(new Font("SansSerif", Font.BOLD, 18));
                p.add(lbl);
                return p;
            }
        };
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}