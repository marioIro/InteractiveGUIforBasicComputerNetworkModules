
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class HttpModule extends JPanel implements CourseModule {
    private final JComboBox<String> methodCombo = new JComboBox<>(new String[]{"GET", "HEAD", "POST"});
    private final JTextField urlField = new JTextField("http://example.org");
    private final JTextArea requestBodyArea = new JTextArea(3, 40);
    private final JTextArea responseHeadersArea = new JTextArea();
    private final JTextArea responseBodyArea = new JTextArea();
    private final JLabel statusLabel = new JLabel("Status: Ready | Latency: - ms");

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public HttpModule() {
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel header = new JLabel("Live HTTP Client & Protocol Inspector");
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(header, BorderLayout.NORTH);

        // Bara superioara pentru cerere
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        JPanel bar = new JPanel(new BorderLayout(8, 8));
        bar.add(methodCombo, BorderLayout.WEST);
        bar.add(urlField, BorderLayout.CENTER);

        JButton sendBtn = new JButton("Send HTTP Request");
        sendBtn.setBackground(new Color(37, 99, 235));
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        sendBtn.addActionListener(e -> sendRequest());
        bar.add(sendBtn, BorderLayout.EAST);

        JScrollPane bodyReqScroll = new JScrollPane(requestBodyArea);
        bodyReqScroll.setBorder(new TitledBorder("Optional Request Body (for POST)"));

        topPanel.add(bar, BorderLayout.NORTH);
        topPanel.add(bodyReqScroll, BorderLayout.CENTER);

        // Panoul divizat pentru raspuns (Headers vs Body)
        responseHeadersArea.setEditable(false);
        responseHeadersArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane headersScroll = new JScrollPane(responseHeadersArea);
        headersScroll.setBorder(new TitledBorder("HTTP Response Headers"));

        responseBodyArea.setEditable(false);
        responseBodyArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane bodyScroll = new JScrollPane(responseBodyArea);
        bodyScroll.setBorder(new TitledBorder("HTTP Response Body"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, headersScroll, bodyScroll);
        splitPane.setDividerLocation(420);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.add(topPanel, BorderLayout.NORTH);
        centerPanel.add(splitPane, BorderLayout.CENTER);

        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        add(centerPanel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    private void sendRequest() {
        String method = (String) methodCombo.getSelectedItem();
        String url = urlField.getText().trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
            urlField.setText(url);
        }

        statusLabel.setText("Status: Sending " + method + " request...");
        responseHeadersArea.setText("");
        responseBodyArea.setText("");

        final String targetUrl = url;
        new SwingWorker<HttpResponse<String>, Void>() {
            private long elapsedMs;

            @Override
            protected HttpResponse<String> doInBackground() throws Exception {
                HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                        .uri(URI.create(targetUrl))
                        .header("User-Agent", "ProtocolSuiteDemonstrator/1.0 (Java)");

                if ("POST".equals(method)) {
                    reqBuilder.POST(HttpRequest.BodyPublishers.ofString(requestBodyArea.getText()));
                } else if ("HEAD".equals(method)) {
                    reqBuilder.method("HEAD", HttpRequest.BodyPublishers.noBody());
                } else {
                    reqBuilder.GET();
                }

                long start = System.nanoTime();
                HttpResponse<String> resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
                elapsedMs = (System.nanoTime() - start) / 1_000_000L;
                return resp;
            }

            @Override
            protected void done() {
                try {
                    HttpResponse<String> resp = get();
                    statusLabel.setText(String.format("Status: HTTP %d | Protocol: %s | Round-Trip Latency: %d ms | Body Size: %d bytes",
                            resp.statusCode(), resp.version(), elapsedMs, resp.body().length()));

                    StringBuilder hdrs = new StringBuilder();
                    resp.headers().map().forEach((k, v) -> hdrs.append(k).append(": ").append(String.join(", ", v)).append("\n"));
                    responseHeadersArea.setText(hdrs.toString());
                    responseBodyArea.setText(resp.body());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusLabel.setText("Status: Error - " + cause.getClass().getSimpleName());
                    responseBodyArea.setText("Request failed:\n" + cause.getMessage());
                }
            }
        }.execute();
    }

    @Override public String getTitle() { return "HTTP Client"; }
    @Override public String getWeekCode() { return "HTTP"; }
    @Override public JPanel getPanel() { return this; }
}