import javax.net.ssl.HttpsURLConnection;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.net.URI;
import java.net.URL;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.Map;

public class HttpsSecurityModule extends JPanel implements CourseModule {
    private final JTextField httpsUrlField = new JTextField("https://www.google.com");
    private final JTextArea tlsCertArea = new JTextArea();
    private final JTextArea cookieCacheArea = new JTextArea();
    private final JLabel summaryLabel = new JLabel("Enter an HTTPS URL to inspect TLS handshake, certificates, cookies, and caching headers.");

    public HttpsSecurityModule() {
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel header = new JLabel("HTTPS / TLS Certificate, Cookies & Caching Inspector");
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(header, BorderLayout.NORTH);

        JPanel topBar = new JPanel(new BorderLayout(10, 10));
        topBar.add(new JLabel("Target HTTPS URL:"), BorderLayout.WEST);
        topBar.add(httpsUrlField, BorderLayout.CENTER);

        JButton inspectBtn = new JButton("Inspect TLS, Cookies & Cache");
        inspectBtn.setBackground(new Color(16, 185, 129));
        inspectBtn.setForeground(Color.WHITE);
        inspectBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        inspectBtn.addActionListener(e -> inspectHttps());
        topBar.add(inspectBtn, BorderLayout.EAST);

        tlsCertArea.setEditable(false);
        tlsCertArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane certScroll = new JScrollPane(tlsCertArea);
        certScroll.setBorder(new TitledBorder("TLS Handshake & X.509 Certificate Chain"));

        cookieCacheArea.setEditable(false);
        cookieCacheArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane ccScroll = new JScrollPane(cookieCacheArea);
        ccScroll.setBorder(new TitledBorder("HTTP Cookies (Set-Cookie) & Caching Directives"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, certScroll, ccScroll);
        splitPane.setDividerLocation(460);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.add(topBar, BorderLayout.NORTH);
        centerPanel.add(splitPane, BorderLayout.CENTER);

        summaryLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        add(centerPanel, BorderLayout.CENTER);
        add(summaryLabel, BorderLayout.SOUTH);
    }

    private void inspectHttps() {
        String rawUrl = httpsUrlField.getText().trim();
        if (!rawUrl.startsWith("https://")) {
            rawUrl = "https://" + rawUrl.replaceFirst("^http://", "");
            httpsUrlField.setText(rawUrl);
        }

        summaryLabel.setText("Connecting and performing TLS handshake...");
        tlsCertArea.setText("");
        cookieCacheArea.setText("");

        final String targetUrl = rawUrl;
        new SwingWorker<Void, Void>() {
            private String certOutput;
            private String ccOutput;
            private String statusText;

            @Override
            protected Void doInBackground() throws Exception {
                long start = System.nanoTime();
                URL url = URI.create(targetUrl).toURL();
                HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                // Declansam cererea si handshake-ul TLS complet inainte de a citi certificatele
                int code = conn.getResponseCode();
                long handshakeMs = (System.nanoTime() - start) / 1_000_000L;

                StringBuilder certSb = new StringBuilder();
                certSb.append("Cipher Suite : ").append(conn.getCipherSuite()).append("\n");
                certSb.append("Handshake RTT: ").append(handshakeMs).append(" ms\n");
                certSb.append("==================================================\n\n");

                Certificate[] certs = conn.getServerCertificates();
                for (int i = 0; i < certs.length; i++) {
                    if (certs[i] instanceof X509Certificate x509) {
                        certSb.append(String.format("--- Certificate [%d] ---\n", i));
                        certSb.append("Subject   : ").append(x509.getSubjectX500Principal()).append("\n");
                        certSb.append("Issuer    : ").append(x509.getIssuerX500Principal()).append("\n");
                        certSb.append("Valid From: ").append(x509.getNotBefore()).append("\n");
                        certSb.append("Valid To  : ").append(x509.getNotAfter()).append("\n");
                        certSb.append("Sig Alg   : ").append(x509.getSigAlgName()).append("\n\n");
                    }
                }

                StringBuilder ccSb = new StringBuilder();
                Map<String, List<String>> headers = conn.getHeaderFields();

                ccSb.append("=== COOKIES (Set-Cookie) ===\n");
                List<String> cookies = headers.get("Set-Cookie");
                if (cookies != null && !cookies.isEmpty()) {
                    for (String c : cookies) {
                        ccSb.append("• ").append(c).append("\n");
                    }
                } else {
                    ccSb.append("(No cookies returned by server on this request)\n");
                }

                ccSb.append("\n=== CACHING HEADERS ===\n");
                String[] cacheKeys = {"Cache-Control", "Expires", "ETag", "Last-Modified", "Age", "Pragma"};
                for (String key : cacheKeys) {
                    if (headers.containsKey(key)) {
                        ccSb.append(String.format("%-15s: %s\n", key, String.join(", ", headers.get(key))));
                    }
                }

                String cipher = conn.getCipherSuite();
                conn.disconnect();
                certOutput = certSb.toString();
                ccOutput = ccSb.toString();
                statusText = String.format("Connected (HTTP %d) | TLS Cipher: %s | Certificates in chain: %d",
                        code, cipher, certs.length);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    tlsCertArea.setText(certOutput);
                    cookieCacheArea.setText(ccOutput);
                    summaryLabel.setText(statusText);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    summaryLabel.setText("TLS Inspection Failed: " + cause.getMessage());
                    tlsCertArea.setText("Error details:\n" + cause);
                }
            }
        }.execute();
    }

    @Override public String getTitle() { return "HTTPS, Cookies & Cache"; }
    @Override public String getWeekCode() { return "HTTPS"; }
    @Override public JPanel getPanel() { return this; }
}