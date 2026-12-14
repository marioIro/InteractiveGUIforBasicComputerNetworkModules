import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class TcpStateModule extends JPanel implements CourseModule {
    private String currentState = "CLOSED";
    private final JLabel stateBanner = new JLabel("Current TCP State: CLOSED", SwingConstants.CENTER);
    private final JTextArea logArea = new JTextArea();
    private final StateCanvas canvas = new StateCanvas();
    private final JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));

    // Tranzitii valide: StareCurenta -> (Eveniment -> StareUrmatoare)
    private final Map<String, Map<String, String>> fsm = new LinkedHashMap<>();

    public TcpStateModule() {
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));
        initFsm();

        JLabel header = new JLabel("TCP Finite State Machine (FSM) Visualizer");
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(header, BorderLayout.NORTH);

        stateBanner.setFont(new Font("Monospaced", Font.BOLD, 16));
        stateBanner.setOpaque(true);
        stateBanner.setBackground(new Color(30, 41, 59));
        stateBanner.setForeground(new Color(56, 189, 248));
        stateBanner.setBorder(new EmptyBorder(10, 10, 10, 10));

        canvas.setPreferredSize(new Dimension(650, 340));
        canvas.setBorder(new TitledBorder("TCP State Transition Diagram (RFC 793)"));

        buttonPanel.setBorder(new TitledBorder("Available TCP Events from Current State"));

        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(new TitledBorder("Transition & Segment Exchange Log"));
        logScroll.setPreferredSize(new Dimension(360, 340));

        JPanel centerLeft = new JPanel(new BorderLayout(10, 10));
        centerLeft.add(stateBanner, BorderLayout.NORTH);
        centerLeft.add(canvas, BorderLayout.CENTER);
        centerLeft.add(buttonPanel, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, centerLeft, logScroll);
        split.setDividerLocation(680);
        add(split, BorderLayout.CENTER);

        updateState("CLOSED", "Initial state (socket created, no connection).");
    }

    private void initFsm() {
        addTransition("CLOSED", "Active Open (Client sends SYN)", "SYN_SENT");
        addTransition("CLOSED", "Passive Open (Server bind/listen)", "LISTEN");

        addTransition("LISTEN", "Recv SYN -> Send SYN+ACK", "SYN_RCVD");
        addTransition("LISTEN", "Close / Timeout", "CLOSED");

        addTransition("SYN_SENT", "Recv SYN+ACK -> Send ACK", "ESTABLISHED");
        addTransition("SYN_SENT", "Recv SYN (Simultaneous) -> Send SYN+ACK", "SYN_RCVD");
        addTransition("SYN_SENT", "Close / Timeout", "CLOSED");

        addTransition("SYN_RCVD", "Recv ACK (3-Way Handshake Done)", "ESTABLISHED");
        addTransition("SYN_RCVD", "Close -> Send FIN", "FIN_WAIT_1");

        addTransition("ESTABLISHED", "Active Close -> Send FIN", "FIN_WAIT_1");
        addTransition("ESTABLISHED", "Recv FIN -> Send ACK", "CLOSE_WAIT");

        addTransition("FIN_WAIT_1", "Recv ACK", "FIN_WAIT_2");
        addTransition("FIN_WAIT_1", "Recv FIN -> Send ACK", "CLOSING");
        addTransition("FIN_WAIT_1", "Recv FIN+ACK -> Send ACK", "TIME_WAIT");

        addTransition("FIN_WAIT_2", "Recv FIN -> Send ACK", "TIME_WAIT");
        addTransition("CLOSING", "Recv ACK", "TIME_WAIT");

        addTransition("CLOSE_WAIT", "App Close -> Send FIN", "LAST_ACK");
        addTransition("LAST_ACK", "Recv ACK", "CLOSED");

        addTransition("TIME_WAIT", "Timeout (2 * MSL)", "CLOSED");
    }

    private void addTransition(String from, String event, String to) {
        fsm.computeIfAbsent(from, k -> new LinkedHashMap<>()).put(event, to);
    }

    private void updateState(String newState, String eventDesc) {
        String prev = currentState;
        currentState = newState;
        stateBanner.setText("Current TCP State: " + currentState);
        logArea.append(String.format("[%s] --(%s)--> [%s]\n", prev, eventDesc, newState));

        buttonPanel.removeAll();
        Map<String, String> actions = fsm.get(currentState);
        if (actions != null) {
            for (Map.Entry<String, String> entry : actions.entrySet()) {
                JButton btn = new JButton(entry.getKey());
                btn.setBackground(new Color(37, 99, 235));
                btn.setForeground(Color.WHITE);
                btn.setFocusPainted(false);
                btn.addActionListener(e -> updateState(entry.getValue(), entry.getKey()));
                buttonPanel.add(btn);
            }
        }
        JButton resetBtn = new JButton("Reset to CLOSED");
        resetBtn.addActionListener(e -> {
            logArea.setText("");
            updateState("CLOSED", "Manual Reset");
        });
        buttonPanel.add(resetBtn);

        buttonPanel.revalidate();
        buttonPanel.repaint();
        canvas.repaint();
    }

    @Override public String getTitle() { return "TCP State Visualizer"; }
    @Override public String getWeekCode() { return "TCP"; }
    @Override public JPanel getPanel() { return this; }

    private class StateCanvas extends JPanel {
        private final Map<String, Point> coords = new LinkedHashMap<>();

        public StateCanvas() {
            coords.put("CLOSED",      new Point(320, 45));
            coords.put("LISTEN",      new Point(500, 100));
            coords.put("SYN_SENT",    new Point(140, 100));
            coords.put("SYN_RCVD",    new Point(500, 165));
            coords.put("ESTABLISHED", new Point(320, 165));
            coords.put("FIN_WAIT_1",  new Point(120, 230));
            coords.put("FIN_WAIT_2",  new Point(120, 295));
            coords.put("CLOSING",     new Point(320, 230));
            coords.put("TIME_WAIT",   new Point(320, 295));
            coords.put("CLOSE_WAIT",  new Point(520, 230));
            coords.put("LAST_ACK",    new Point(520, 295));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Desenam legaturile principale
            g2.setColor(Color.LIGHT_GRAY);
            drawLine(g2, "CLOSED", "SYN_SENT");
            drawLine(g2, "CLOSED", "LISTEN");
            drawLine(g2, "LISTEN", "SYN_RCVD");
            drawLine(g2, "SYN_SENT", "ESTABLISHED");
            drawLine(g2, "SYN_RCVD", "ESTABLISHED");
            drawLine(g2, "ESTABLISHED", "FIN_WAIT_1");
            drawLine(g2, "ESTABLISHED", "CLOSE_WAIT");
            drawLine(g2, "FIN_WAIT_1", "FIN_WAIT_2");
            drawLine(g2, "FIN_WAIT_1", "CLOSING");
            drawLine(g2, "FIN_WAIT_2", "TIME_WAIT");
            drawLine(g2, "CLOSING", "TIME_WAIT");
            drawLine(g2, "CLOSE_WAIT", "LAST_ACK");
            drawLine(g2, "LAST_ACK", "CLOSED");
            drawLine(g2, "TIME_WAIT", "CLOSED");

            // Desenam nodurile (starile TCP)
            for (Map.Entry<String, Point> e : coords.entrySet()) {
                String st = e.getKey();
                Point p = e.getValue();
                boolean active = st.equals(currentState);

                int w = 116, h = 30;
                g2.setColor(active ? new Color(16, 185, 129) : new Color(241, 245, 249));
                g2.fillRoundRect(p.x - w / 2, p.y - h / 2, w, h, 12, 12);

                g2.setColor(active ? new Color(6, 95, 70) : Color.DARK_GRAY);
                g2.setStroke(new BasicStroke(active ? 2.5f : 1.2f));
                g2.drawRoundRect(p.x - w / 2, p.y - h / 2, w, h, 12, 12);

                g2.setColor(active ? Color.WHITE : Color.BLACK);
                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(st, p.x - fm.stringWidth(st) / 2, p.y + 4);
            }
        }

        private void drawLine(Graphics2D g2, String s1, String s2) {
            Point p1 = coords.get(s1);
            Point p2 = coords.get(s2);
            if (p1 != null && p2 != null) {
                g2.drawLine(p1.x, p1.y, p2.x, p2.y);
            }
        }
    }
}