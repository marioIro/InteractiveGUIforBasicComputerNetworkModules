
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.net.InetAddress;
import java.util.Hashtable;

public class DnsModule extends JPanel implements CourseModule {
    private final JTextField domainField = new JTextField("unitbv.ro");
    private final JComboBox<String> recordTypeCombo = new JComboBox<>(new String[]{"ALL (System + DNS)", "A", "AAAA", "MX", "NS", "TXT", "CNAME"});
    private final JTextField dnsServerField = new JTextField("8.8.8.8");
    private final JTextArea resultArea = new JTextArea();
    private final JLabel statusLabel = new JLabel("Status: Ready | Query Latency: - ms");

    public DnsModule() {
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel header = new JLabel("DNS Resolver & Resource Record Inspector");
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(header, BorderLayout.NORTH);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        controls.setBorder(new TitledBorder("DNS Query Parameters"));
        controls.add(new JLabel("Domain:"));
        domainField.setPreferredSize(new Dimension(200, 28));
        controls.add(domainField);

        controls.add(new JLabel("Record Type:"));
        controls.add(recordTypeCombo);

        controls.add(new JLabel("DNS Server:"));
        dnsServerField.setPreferredSize(new Dimension(110, 28));
        controls.add(dnsServerField);

        JButton queryBtn = new JButton("Resolve DNS");
        queryBtn.setBackground(new Color(37, 99, 235));
        queryBtn.setForeground(Color.WHITE);
        queryBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        queryBtn.addActionListener(e -> resolveDns());
        controls.add(queryBtn);

        resultArea.setEditable(false);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(resultArea);
        scroll.setBorder(new TitledBorder("DNS Response & Resource Records"));

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.add(controls, BorderLayout.NORTH);
        center.add(scroll, BorderLayout.CENTER);

        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        add(center, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    private void resolveDns() {
        String domain = domainField.getText().trim();
        String recType = (String) recordTypeCombo.getSelectedItem();
        String server = dnsServerField.getText().trim();

        if (domain.isEmpty()) return;
        statusLabel.setText("Status: Querying DNS server " + server + "...");
        resultArea.setText("");

        new SwingWorker<String, Void>() {
            private long elapsedMs;

            @Override
            protected String doInBackground() throws Exception {
                long start = System.nanoTime();
                StringBuilder sb = new StringBuilder();
                sb.append("Query Domain : ").append(domain).append("\n");
                sb.append("DNS Resolver : ").append(server).append(" (UDP/TCP Port 53)\n");
                sb.append("=========================================================\n\n");

                if ("ALL (System + DNS)".equals(recType)) {
                    sb.append("--- 1. System Resolver (InetAddress A / AAAA) ---\n");
                    InetAddress[] addresses = InetAddress.getAllByName(domain);
                    for (InetAddress addr : addresses) {
                        String ipType = addr.getAddress().length == 4 ? "IPv4 (A)" : "IPv6 (AAAA)";
                        sb.append(String.format("  %-12s -> %s (Canonical: %s)\n",
                                ipType, addr.getHostAddress(), addr.getCanonicalHostName()));
                    }
                    sb.append("\n--- 2. Authoritative / Public DNS Records (@").append(server).append(") ---\n");
                    String[] types = {"A", "AAAA", "MX", "NS", "TXT"};
                    for (String t : types) {
                        appendRecords(sb, domain, t, server);
                    }
                } else {
                    sb.append("--- DNS ").append(recType).append(" Records (@").append(server).append(") ---\n");
                    appendRecords(sb, domain, recType, server);
                }

                elapsedMs = (System.nanoTime() - start) / 1_000_000L;
                return sb.toString();
            }

            private void appendRecords(StringBuilder sb, String dom, String type, String dnsSrv) {
                try {
                    Hashtable<String, String> env = new Hashtable<>();
                    env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
                    env.put("java.naming.provider.url", "dns://" + dnsSrv);
                    DirContext ctx = new InitialDirContext(env);
                    Attributes attrs = ctx.getAttributes(dom, new String[]{type});
                    Attribute attr = attrs.get(type);
                    if (attr != null) {
                        for (int i = 0; i < attr.size(); i++) {
                            sb.append(String.format("  [%-5s] %s\n", type, attr.get(i)));
                        }
                    } else {
                        sb.append(String.format("  [%-5s] (No records found)\n", type));
                    }
                    ctx.close();
                } catch (Exception e) {
                    sb.append(String.format("  [%-5s] Query info: %s\n", type, e.getMessage()));
                }
            }

            @Override
            protected void done() {
                try {
                    resultArea.setText(get());
                    statusLabel.setText(String.format("Status: Resolved '%s' | Query RTT: %d ms", domain, elapsedMs));
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusLabel.setText("Status: DNS Lookup Failed");
                    resultArea.setText("Error: " + cause.getMessage());
                }
            }
        }.execute();
    }

    @Override public String getTitle() { return "DNS Client"; }
    @Override public String getWeekCode() { return "DNS"; }
    @Override public JPanel getPanel() { return this; }
}