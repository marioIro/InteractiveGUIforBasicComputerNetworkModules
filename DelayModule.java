import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;

public class DelayModule extends JPanel implements CourseModule {
    private final JTextField packetSizeField = new JTextField("1500");      // Bytes
    private final JTextField bandwidthField = new JTextField("100");        // Mbps
    private final JTextField distanceField = new JTextField("450");         // km (ex: Cluj-Bucuresti)
    private final JTextField propSpeedField = new JTextField("200000");     // km/s (fibra optica)
    private final JTextField procDelayField = new JTextField("0.02");       // ms
    private final JTextField queuePacketsField = new JTextField("5");       // pachete in coada
    private final JTextField hopsField = new JTextField("3");               // numar de link-uri

    private final JTextArea resultArea = new JTextArea();
    private final DelayBarPanel barPanel = new DelayBarPanel();

    public DelayModule() {
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel header = new JLabel("W1: End-to-End Network Delay Calculator");
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(header, BorderLayout.NORTH);

        JPanel inputPanel = new JPanel(new GridLayout(8, 2, 10, 10));
        inputPanel.setBorder(new TitledBorder("Link & Packet Parameters"));

        inputPanel.add(new JLabel("Packet Size L (Bytes):"));
        inputPanel.add(packetSizeField);
        inputPanel.add(new JLabel("Link Bandwidth R (Mbps):"));
        inputPanel.add(bandwidthField);
        inputPanel.add(new JLabel("Link Distance d (km):"));
        inputPanel.add(distanceField);
        inputPanel.add(new JLabel("Propagation Speed s (km/s):"));
        inputPanel.add(propSpeedField);
        inputPanel.add(new JLabel("Processing Delay per hop (ms):"));
        inputPanel.add(procDelayField);
        inputPanel.add(new JLabel("Packets ahead in queue:"));
        inputPanel.add(queuePacketsField);
        inputPanel.add(new JLabel("Number of Hops (Links):"));
        inputPanel.add(hopsField);

        JButton calcBtn = new JButton("Calculate Delay");
        calcBtn.setBackground(new Color(37, 99, 235));
        calcBtn.setForeground(Color.WHITE);
        calcBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        calcBtn.addActionListener(e -> calculate());
        inputPanel.add(new JLabel(""));
        inputPanel.add(calcBtn);

        JPanel rightPanel = new JPanel(new BorderLayout(10, 10));
        resultArea.setEditable(false);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        resultArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        JScrollPane scrollPane = new JScrollPane(resultArea);
        scrollPane.setBorder(new TitledBorder("Calculation Breakdown"));

        barPanel.setPreferredSize(new Dimension(400, 90));
        barPanel.setBorder(new TitledBorder("Visual Delay Distribution (Single Hop)"));

        rightPanel.add(scrollPane, BorderLayout.CENTER);
        rightPanel.add(barPanel, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inputPanel, rightPanel);
        splitPane.setDividerLocation(420);
        add(splitPane, BorderLayout.CENTER);

        calculate();
    }

    private void calculate() {
        try {
            double L_bits = Double.parseDouble(packetSizeField.getText()) * 8.0;
            double R_bps = Double.parseDouble(bandwidthField.getText()) * 1_000_000.0;
            double d_km = Double.parseDouble(distanceField.getText());
            double s_kms = Double.parseDouble(propSpeedField.getText());
            double d_proc = Double.parseDouble(procDelayField.getText());
            int q_pkts = Integer.parseInt(queuePacketsField.getText());
            int hops = Integer.parseInt(hopsField.getText());

            if (R_bps <= 0 || s_kms <= 0 || hops <= 0) {
                throw new IllegalArgumentException("Values must be > 0.");
            }

            double d_trans = (L_bits / R_bps) * 1000.0;
            double d_prop = (d_km / s_kms) * 1000.0;
            double d_queue = q_pkts * d_trans;
            double d_nodal = d_proc + d_queue + d_trans + d_prop;
            double d_endToEnd = d_nodal * hops;

            String sb = String.format(
                "=== SINGLE HOP DELAY ===\n" +
                "1. Transmission Delay (L/R) : %.4f ms\n" +
                "2. Propagation Delay (d/s)  : %.4f ms\n" +
                "3. Processing Delay         : %.4f ms\n" +
                "4. Queueing Delay (N * L/R) : %.4f ms\n" +
                "----------------------------------------\n" +
                "Total Nodal Delay           : %.4f ms\n\n" +
                "=== END-TO-END (%d HOPS) ===\n" +
                "Total End-to-End Delay      : %.4f ms\n" +
                "Bottleneck Analysis         : %s\n",
                d_trans, d_prop, d_proc, d_queue, d_nodal, hops, d_endToEnd,
                (d_prop > d_trans) ? "Propagation-bound (long distance)" : "Bandwidth-bound (transmission/queue)"
            );
            resultArea.setText(sb);
            barPanel.setValues(d_trans, d_prop, d_proc, d_queue);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override public String getTitle() { return "Delay Calculator"; }
    @Override public String getWeekCode() { return "W1"; }
    @Override public JPanel getPanel() { return this; }

    private static class DelayBarPanel extends JPanel {
        private double trans, prop, proc, queue;

        public void setValues(double trans, double prop, double proc, double queue) {
            this.trans = trans; this.prop = prop; this.proc = proc; this.queue = queue;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            double total = trans + prop + proc + queue;
            if (total <= 0) return;

            int w = getWidth() - 30, h = 25, x = 15, y = 25;
            int wTrans = (int) ((trans / total) * w);
            int wProp = (int) ((prop / total) * w);
            int wProc = (int) ((proc / total) * w);
            int wQueue = w - (wTrans + wProp + wProc);

            g.setColor(new Color(59, 130, 246)); g.fillRect(x, y, wTrans, h);
            g.setColor(new Color(16, 185, 129)); g.fillRect(x + wTrans, y, wProp, h);
            g.setColor(new Color(245, 158, 11)); g.fillRect(x + wTrans + wProp, y, wProc, h);
            g.setColor(new Color(239, 68, 68));  g.fillRect(x + wTrans + wProp + wProc, y, wQueue, h);

            g.setColor(Color.DARK_GRAY);
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.drawString("Blue: Trans | Green: Prop | Orange: Proc | Red: Queue", 15, 68);
        }
    }
}