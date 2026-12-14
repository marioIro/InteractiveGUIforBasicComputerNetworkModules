
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

public class SmtpModule extends JPanel implements CourseModule {
    private final JTextField hostField = new JTextField("smtp.gmail.com");
    private final JTextField portField = new JTextField("587");
    private final JTextField fromField = new JTextField("student@unitbv.ro");
    private final JTextField toField = new JTextField("profesor@unitbv.ro");
    private final JTextField subjectField = new JTextField("Test SMTP Protocol C36");
    private final JTextArea bodyArea = new JTextArea("Salut!\nAcesta este un mesaj trimis prin protocolul SMTP.");
    private final JTextArea transcriptArea = new JTextArea();
    private final JCheckBox liveModeCheck = new JCheckBox("Live TCP Socket Connection (uncheck for RFC Simulation)", true);

    public SmtpModule() {
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel header = new JLabel("SMTP Email Client & Protocol Transcript");
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(header, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridLayout(6, 2, 8, 8));
        formPanel.setBorder(new TitledBorder("SMTP Server & Envelope Parameters"));
        formPanel.add(new JLabel("SMTP Host:")); formPanel.add(hostField);
        formPanel.add(new JLabel("SMTP Port (25 / 587 / 1025):")); formPanel.add(portField);
        formPanel.add(new JLabel("MAIL FROM:")); formPanel.add(fromField);
        formPanel.add(new JLabel("RCPT TO:")); formPanel.add(toField);
        formPanel.add(new JLabel("Subject:")); formPanel.add(subjectField);
        formPanel.add(new JLabel("Mode:")); formPanel.add(liveModeCheck);

        JScrollPane bodyScroll = new JScrollPane(bodyArea);
        bodyScroll.setBorder(new TitledBorder("Email Body (DATA payload)"));
        bodyScroll.setPreferredSize(new Dimension(380, 120));

        JButton sendBtn = new JButton("Execute SMTP Session");
        sendBtn.setBackground(new Color(16, 185, 129));
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        sendBtn.addActionListener(e -> runSmtp());

        JPanel leftPanel = new JPanel(new BorderLayout(10, 10));
        leftPanel.add(formPanel, BorderLayout.NORTH);
        leftPanel.add(bodyScroll, BorderLayout.CENTER);
        leftPanel.add(sendBtn, BorderLayout.SOUTH);

        transcriptArea.setEditable(false);
        transcriptArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane transScroll = new JScrollPane(transcriptArea);
        transScroll.setBorder(new TitledBorder("Client <-> Server SMTP Command Transcript (RFC 5321)"));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, transScroll);
        split.setDividerLocation(430);
        add(split, BorderLayout.CENTER);
    }

    private void runSmtp() {
        String host = hostField.getText().trim();
        int port = Integer.parseInt(portField.getText().trim());
        String from = fromField.getText().trim();
        String to = toField.getText().trim();
        String subject = subjectField.getText().trim();
        String body = bodyArea.getText();
        boolean isLive = liveModeCheck.isSelected();

        transcriptArea.setText("");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                StringBuilder log = new StringBuilder();
                if (!isLive) {
                    log.append("=== SIMULATED RFC 5321 SMTP DIALOGUE ===\n");
                    log.append("S: 220 ").append(host).append(" ESMTP Service Ready\n");
                    log.append("C: EHLO protocol-suite.local\n");
                    log.append("S: 250-").append(host).append(" Hello\n");
                    log.append("S: 250-SIZE 35882577\n");
                    log.append("S: 250 STARTTLS\n");
                    log.append("C: MAIL FROM:<").append(from).append(">\n");
                    log.append("S: 250 2.1.0 OK\n");
                    log.append("C: RCPT TO:<").append(to).append(">\n");
                    log.append("S: 250 2.1.5 OK\n");
                    log.append("C: DATA\n");
                    log.append("S: 354 End data with <CR><LF>.<CR><LF>\n");
                    log.append("C: From: ").append(from).append("\n");
                    log.append("C: To: ").append(to).append("\n");
                    log.append("C: Subject: ").append(subject).append("\n\n");
                    log.append("C: ").append(body.replace("\n", "\nC: ")).append("\n");
                    log.append("C: .\n");
                    log.append("S: 250 2.0.0 OK: queued as MSG-98412\n");
                    log.append("C: QUIT\n");
                    log.append("S: 221 2.0.0 Bye\n");
                    return log.toString();
                }

                log.append("=== LIVE TCP SOCKET SMTP HANDSHAKE (").append(host).append(":").append(port).append(") ===\n");
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(host, port), 6000);
                    socket.setSoTimeout(6000);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

                    log.append("S: ").append(in.readLine()).append("\n");

                    String ehlo = "EHLO protocol-suite.local";
                    log.append("C: ").append(ehlo).append("\n");
                    out.println(ehlo);

                    String line;
                    while ((line = in.readLine()) != null) {
                        log.append("S: ").append(line).append("\n");
                        if (line.length() >= 4 && line.charAt(3) == ' ') break;
                    }

                    log.append("\n[Note] Server responded live! Public relays require STARTTLS + AUTH before MAIL FROM.\n");
                    String quit = "QUIT";
                    log.append("C: ").append(quit).append("\n");
                    out.println(quit);
                    log.append("S: ").append(in.readLine()).append("\n");
                } catch (Exception ex) {
                    log.append("Connection Error: ").append(ex.getMessage()).append("\n");
                    log.append("Tip: Uncheck 'Live TCP Socket Connection' to view full offline RFC 5321 flow.\n");
                }
                return log.toString();
            }

            @Override
            protected void done() {
                try {
                    transcriptArea.setText(get());
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    @Override public String getTitle() { return "SMTP Sender"; }
    @Override public String getWeekCode() { return "SMTP"; }
    @Override public JPanel getPanel() { return this; }
}