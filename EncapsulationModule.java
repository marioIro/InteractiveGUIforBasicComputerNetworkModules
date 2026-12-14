
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.charset.StandardCharsets;

public class EncapsulationModule extends JPanel implements CourseModule {
    private final JTextField payloadField = new JTextField("GET /index.html HTTP/1.1");
    private final JComboBox<String> transportCombo = new JComboBox<>(new String[]{"TCP (20 bytes header)", "UDP (8 bytes header)"});
    private final JTextArea stackVisualArea = new JTextArea();
    private final JLabel overheadLabel = new JLabel();

    // Packet Capture Viewer components
    private final DefaultTableModel packetTableModel;
    private final JTextArea packetDetailArea = new JTextArea();

    public EncapsulationModule() {
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel header = new JLabel("W2: Protocol Stack Encapsulation & Packet Capture Viewer");
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        // TAB 1: Encapsulation Simulator
        JPanel encapPanel = new JPanel(new BorderLayout(10, 10));
        encapPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel topControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topControls.add(new JLabel("Application Message:"));
        payloadField.setPreferredSize(new Dimension(280, 28));
        topControls.add(payloadField);
        topControls.add(new JLabel("Transport:"));
        topControls.add(transportCombo);

        JButton encapBtn = new JButton("Encapsulate Down Stack");
        encapBtn.setBackground(new Color(37, 99, 235));
        encapBtn.setForeground(Color.WHITE);
        encapBtn.addActionListener(e -> runEncapsulation());
        topControls.add(encapBtn);

        stackVisualArea.setEditable(false);
        stackVisualArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane stackScroll = new JScrollPane(stackVisualArea);
        stackScroll.setBorder(new TitledBorder("5-Layer Internet Protocol Stack (Top-Down Encapsulation)"));

        overheadLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        overheadLabel.setBorder(new EmptyBorder(8, 5, 8, 5));

        encapPanel.add(topControls, BorderLayout.NORTH);
        encapPanel.add(stackScroll, BorderLayout.CENTER);
        encapPanel.add(overheadLabel, BorderLayout.SOUTH);

        // TAB 2: Packet Capture Viewer (Wireshark Lite)
        JPanel capturePanel = new JPanel(new BorderLayout(10, 10));
        capturePanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        String[] cols = {"No.", "Time", "Source IP", "Destination IP", "Protocol", "Length", "Info"};
        packetTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable packetTable = new JTable(packetTableModel);
        packetTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loadSampleCaptures();

        packetDetailArea.setEditable(false);
        packetDetailArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane detailScroll = new JScrollPane(packetDetailArea);
        detailScroll.setBorder(new TitledBorder("Decoded Protocol Headers (Layer 2 -> Layer 5)"));

        packetTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && packetTable.getSelectedRow() != -1) {
                showPacketDetails(packetTable.getSelectedRow());
            }
        });

        JSplitPane capSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(packetTable), detailScroll);
        capSplit.setDividerLocation(180);
        capturePanel.add(capSplit, BorderLayout.CENTER);

        tabs.addTab("1. Encapsulation & Header Overhead", encapPanel);
        tabs.addTab("2. Packet Capture Viewer (Wireshark-style)", capturePanel);
        add(tabs, BorderLayout.CENTER);

        runEncapsulation();
        packetTable.setRowSelectionInterval(0, 0);
    }

    private void runEncapsulation() {
        String msg = payloadField.getText();
        byte[] appBytes = msg.getBytes(StandardCharsets.UTF_8);
        int appLen = appBytes.length;
        boolean isTcp = transportCombo.getSelectedIndex() == 0;
        int transHeader = isTcp ? 20 : 8;
        int ipHeader = 20;
        int ethHeaderAndTrailer = 18; // 14B header + 4B FCS trailer

        int segmentLen = appLen + transHeader;
        int datagramLen = segmentLen + ipHeader;
        int frameLen = datagramLen + ethHeaderAndTrailer;
        int totalOverhead = transHeader + ipHeader + ethHeaderAndTrailer;
        double overheadPct = (totalOverhead * 100.0) / frameLen;

        StringBuilder sb = new StringBuilder();
        sb.append("[Layer 5: APPLICATION]  PDU: Message (").append(appLen).append(" bytes)\n");
        sb.append("   Payload: \"").append(msg).append("\"\n\n");

        sb.append("[Layer 4: TRANSPORT]    PDU: ").append(isTcp ? "TCP Segment" : "UDP Datagram")
          .append(" (").append(segmentLen).append(" bytes)\n");
        sb.append("   +-------------------------------------------------------------+\n");
        sb.append(String.format("   | %s Header (%dB): SrcPort=54321, DstPort=80%s |\n",
                isTcp ? "TCP" : "UDP", transHeader, isTcp ? ", Seq=1001, SYN" : ", Len=" + segmentLen));
        sb.append("   +-------------------------------------------------------------+\n");
        sb.append("   | Application Data (").append(appLen).append("B)                                      |\n");
        sb.append("   +-------------------------------------------------------------+\n\n");

        sb.append("[Layer 3: NETWORK]      PDU: IPv4 Datagram (").append(datagramLen).append(" bytes)\n");
        sb.append("   +-------------------------------------------------------------+\n");
        sb.append("   | IPv4 Header (20B): Src=10.20.3.57, Dst=93.184.216.34, TTL=64|\n");
        sb.append("   +-------------------------------------------------------------+\n");
        sb.append("   | L4 Header + Data (").append(segmentLen).append("B)                                    |\n");
        sb.append("   +-------------------------------------------------------------+\n\n");

        sb.append("[Layer 2: LINK]         PDU: Ethernet Frame (").append(frameLen).append(" bytes)\n");
        sb.append("   +-------------------------------------------------------------------+\n");
        sb.append("   | Eth Hdr (14B): DstMAC=00:1A:2B:3C:4D:5E, SrcMAC=50:54:FF:12:34:56 |\n");
        sb.append("   +-------------------------------------------------------------------+\n");
        sb.append("   | IPv4 Datagram (").append(datagramLen).append("B)                                              |\n");
        sb.append("   +-------------------------------------------------------------------+\n");
        sb.append("   | Ethernet FCS Trailer (4B): CRC-32 Checksum                        |\n");
        sb.append("   +-------------------------------------------------------------------+\n\n");

        sb.append("[Layer 1: PHYSICAL]     PDU: Bits on wire (").append(frameLen * 8).append(" bits)\n");
        sb.append("   Binary stream: ").append(toBinaryPreview(appBytes));

        stackVisualArea.setText(sb.toString());
        overheadLabel.setText(String.format(
                "Total Frame Size: %d bytes | Useful Payload: %d bytes | Protocol Overhead: %d bytes (%.1f%%)",
                frameLen, appLen, totalOverhead, overheadPct));
    }

    private String toBinaryPreview(byte[] data) {
        StringBuilder bits = new StringBuilder();
        int limit = Math.min(data.length, 6);
        for (int i = 0; i < limit; i++) {
            bits.append(String.format("%8s", Integer.toBinaryString(data[i] & 0xFF)).replace(' ', '0')).append(" ");
        }
        return bits.append("...").toString();
    }

    private void loadSampleCaptures() {
        packetTableModel.addRow(new Object[]{1, "0.000000", "10.20.3.57", "10.20.0.53", "DNS", 74, "Standard query 0x1a2b A example.org"});
        packetTableModel.addRow(new Object[]{2, "0.014210", "10.20.0.53", "10.20.3.57", "DNS", 90, "Standard query response A 93.184.216.34"});
        packetTableModel.addRow(new Object[]{3, "0.015100", "10.20.3.57", "93.184.216.34", "TCP", 74, "54321 -> 80 [SYN] Seq=0 Win=64240 MSS=1460"});
        packetTableModel.addRow(new Object[]{4, "0.046500", "93.184.216.34", "10.20.3.57", "TCP", 74, "80 -> 54321 [SYN, ACK] Seq=0 Ack=1 Win=65535"});
        packetTableModel.addRow(new Object[]{5, "0.047010", "10.20.3.57", "93.184.216.34", "HTTP", 142, "GET / HTTP/1.1 (Host: example.org)"});
    }

    private void showPacketDetails(int row) {
        String proto = packetTableModel.getValueAt(row, 4).toString();
        String src = packetTableModel.getValueAt(row, 2).toString();
        String dst = packetTableModel.getValueAt(row, 3).toString();
        String info = packetTableModel.getValueAt(row, 6).toString();

        String details = String.format(
            "Frame %s: %s bytes on wire\n" +
            "▼ Ethernet II, Src: 50:54:ff:12:34:56, Dst: 00:1a:2b:3c:4d:5e\n" +
            "    Type: IPv4 (0x0800)\n" +
            "▼ Internet Protocol Version 4, Src: %s, Dst: %s\n" +
            "    Header Length: 20 bytes | Time to Live (TTL): 64 | Protocol: %s\n" +
            "▼ Transport & Application Layer (%s)\n" +
            "    Summary: %s\n",
            packetTableModel.getValueAt(row, 0), packetTableModel.getValueAt(row, 5),
            src, dst, proto.equals("DNS") ? "UDP (17)" : "TCP (6)", proto, info
        );
        packetDetailArea.setText(details);
    }

    @Override public String getTitle() { return "Encapsulation & Capture"; }
    @Override public String getWeekCode() { return "W2"; }
    @Override public JPanel getPanel() { return this; }
}