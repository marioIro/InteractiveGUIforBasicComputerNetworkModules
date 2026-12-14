import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class SocketPlaygroundModule extends JPanel implements CourseModule {
    private final JComboBox<String> protocolCombo = new JComboBox<>(new String[]{"TCP (Stream Socket)", "UDP (Datagram Socket)"});
    private final JTextField portField = new JTextField("9090");
    private final JButton startServerBtn = new JButton("Start Local Echo Server");
    private final JButton stopServerBtn = new JButton("Stop Server");
    private final JTextArea serverLogArea = new JTextArea();

    private final JTextField targetHostField = new JTextField("127.0.0.1");
    private final JTextField targetPortField = new JTextField("9090");
    private final JTextField messageField = new JTextField("Hello from Java Socket!");
    private final JTextArea clientLogArea = new JTextArea();

    private volatile boolean serverRunning = false;
    private ServerSocket tcpServerSocket;
    private DatagramSocket udpServerSocket;

    public SocketPlaygroundModule() {
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel header = new JLabel("Java Socket Programming Playground (TCP & UDP)");
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(header, BorderLayout.NORTH);

        // STANGA: Server local
        JPanel serverPanel = new JPanel(new BorderLayout(10, 10));
        serverPanel.setBorder(new TitledBorder("1. Local Echo Server"));

        JPanel srvControls = new JPanel(new GridLayout(3, 2, 6, 6));
        srvControls.add(new JLabel("Protocol:")); srvControls.add(protocolCombo);
        srvControls.add(new JLabel("Listen Port:")); srvControls.add(portField);

        startServerBtn.setBackground(new Color(16, 185, 129));
        startServerBtn.setForeground(Color.WHITE);
        stopServerBtn.setEnabled(false);

        startServerBtn.addActionListener(e -> startServer());
        stopServerBtn.addActionListener(e -> stopServer());

        srvControls.add(startServerBtn);
        srvControls.add(stopServerBtn);

        serverLogArea.setEditable(false);
        serverLogArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        serverPanel.add(srvControls, BorderLayout.NORTH);
        serverPanel.add(new JScrollPane(serverLogArea), BorderLayout.CENTER);

        // DREAPTA: Client
        JPanel clientPanel = new JPanel(new BorderLayout(10, 10));
        clientPanel.setBorder(new TitledBorder("2. Socket Client"));

        JPanel cliControls = new JPanel(new GridLayout(4, 2, 6, 6));
        cliControls.add(new JLabel("Target Host:")); cliControls.add(targetHostField);
        cliControls.add(new JLabel("Target Port:")); cliControls.add(targetPortField);
        cliControls.add(new JLabel("Message:")); cliControls.add(messageField);

        JButton sendBtn = new JButton("Send Packet / Message");
        sendBtn.setBackground(new Color(37, 99, 235));
        sendBtn.setForeground(Color.WHITE);
        sendBtn.addActionListener(e -> sendClientMessage());
        cliControls.add(new JLabel(""));
        cliControls.add(sendBtn);

        clientLogArea.setEditable(false);
        clientLogArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        clientPanel.add(cliControls, BorderLayout.NORTH);
        clientPanel.add(new JScrollPane(clientLogArea), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, serverPanel, clientPanel);
        split.setDividerLocation(510);
        add(split, BorderLayout.CENTER);
    }

    private void startServer() {
        int port = Integer.parseInt(portField.getText().trim());
        boolean isTcp = protocolCombo.getSelectedIndex() == 0;
        serverRunning = true;
        startServerBtn.setEnabled(false);
        stopServerBtn.setEnabled(true);
        protocolCombo.setEnabled(false);

        new Thread(() -> {
            try {
                if (isTcp) {
                    tcpServerSocket = new ServerSocket(port);
                    appendServer("[TCP Server] Listening on port " + port + "...\n");
                    while (serverRunning) {
                        Socket client = tcpServerSocket.accept();
                        new Thread(() -> handleTcpClient(client)).start();
                    }
                } else {
                    udpServerSocket = new DatagramSocket(port);
                    appendServer("[UDP Server] Bound to port " + port + "...\n");
                    byte[] buf = new byte[1024];
                    while (serverRunning) {
                        DatagramPacket pkt = new DatagramPacket(buf, buf.length);
                        udpServerSocket.receive(pkt);
                        String msg = new String(pkt.getData(), 0, pkt.getLength(), StandardCharsets.UTF_8);
                        appendServer(String.format("[UDP Recv from %s:%d] %s\n",
                                pkt.getAddress().getHostAddress(), pkt.getPort(), msg));

                        String reply = "ECHO(" + msg.toUpperCase() + ")";
                        byte[] outBytes = reply.getBytes(StandardCharsets.UTF_8);
                        udpServerSocket.send(new DatagramPacket(outBytes, outBytes.length, pkt.getAddress(), pkt.getPort()));
                    }
                }
            } catch (Exception ex) {
                if (serverRunning) appendServer("[Server Error] " + ex.getMessage() + "\n");
            }
        }).start();
    }

    private void handleTcpClient(Socket client) {
        try (client;
             BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(client.getOutputStream(), true, StandardCharsets.UTF_8)) {
            String line = in.readLine();
            if (line != null) {
                appendServer(String.format("[TCP Recv from %s:%d] %s\n",
                        client.getInetAddress().getHostAddress(), client.getPort(), line));
                out.println("ECHO(" + line.toUpperCase() + ")");
            }
        } catch (Exception ignored) {}
    }

    private void stopServer() {
        serverRunning = false;
        try { if (tcpServerSocket != null) tcpServerSocket.close(); } catch (Exception ignored) {}
        if (udpServerSocket != null) udpServerSocket.close();
        startServerBtn.setEnabled(true);
        stopServerBtn.setEnabled(false);
        protocolCombo.setEnabled(true);
        appendServer("[Server] Stopped.\n");
    }

    private void sendClientMessage() {
        String host = targetHostField.getText().trim();
        int port = Integer.parseInt(targetPortField.getText().trim());
        String msg = messageField.getText();
        boolean isTcp = protocolCombo.getSelectedIndex() == 0;

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                long start = System.nanoTime();
                if (isTcp) {
                    try (Socket s = new Socket()) {
                        s.connect(new InetSocketAddress(host, port), 4000);
                        s.setSoTimeout(4000);
                        PrintWriter out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8);
                        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                        out.println(msg);
                        String resp = in.readLine();
                        long rttUs = (System.nanoTime() - start) / 1_000L;
                        return String.format("[TCP Sent] \"%s\"\n[TCP Recv] \"%s\" (RTT: %d µs)\n\n", msg, resp, rttUs);
                    }
                } else {
                    try (DatagramSocket ds = new DatagramSocket()) {
                        ds.setSoTimeout(4000);
                        byte[] data = msg.getBytes(StandardCharsets.UTF_8);
                        ds.send(new DatagramPacket(data, data.length, InetAddress.getByName(host), port));
                        byte[] buf = new byte[1024];
                        DatagramPacket respPkt = new DatagramPacket(buf, buf.length);
                        ds.receive(respPkt);
                        String resp = new String(respPkt.getData(), 0, respPkt.getLength(), StandardCharsets.UTF_8);
                        long rttUs = (System.nanoTime() - start) / 1_000L;
                        return String.format("[UDP Sent] \"%s\"\n[UDP Recv] \"%s\" (RTT: %d µs)\n\n", msg, resp, rttUs);
                    }
                }
            }

            @Override
            protected void done() {
                try {
                    clientLogArea.append(get());
                } catch (Exception ex) {
                    Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                    clientLogArea.append("[Client Error] " + c.getMessage() + "\n\n");
                }
            }
        }.execute();
    }

    private void appendServer(String text) {
        SwingUtilities.invokeLater(() -> serverLogArea.append(text));
    }

    @Override public String getTitle() { return "Socket Playground"; }
    @Override public String getWeekCode() { return "SOCKET"; }
    @Override public JPanel getPanel() { return this; }
}