import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

public class QuizModule extends JPanel implements CourseModule {

    private static final Path RESULTS_FILE = Paths.get("quiz_results.csv");

    private static class Question {
        String topic;
        String text;
        List<String> options;
        String correctAnswer;

        Question(String topic, String text, String correctAnswer, String... wrongOptions) {
            this.topic = topic;
            this.text = text;
            this.correctAnswer = correctAnswer;
            this.options = new ArrayList<>();
            this.options.add(correctAnswer);
            this.options.addAll(Arrays.asList(wrongOptions));
        }
    }

    private final List<Question> allQuestions = new ArrayList<>();
    private List<Question> sessionQuestions = new ArrayList<>();
    private int currentIndex = 0;
    private int score = 0;
    private boolean answeredCurrent = false;

    // UI Components
    private final JTextField userField = new JTextField(14);
    private final JLabel progressLabel = new JLabel("Întrebarea 0 / 0 | Scor: 0");
    private final JLabel topicLabel = new JLabel("Săptămâna: -");
    private final JTextArea questionArea = new JTextArea(3, 40);
    private final JRadioButton[] optionButtons = new JRadioButton[4];
    private final ButtonGroup optionsGroup = new ButtonGroup();
    private final JLabel feedbackLabel = new JLabel(" ");
    private final JButton submitButton = new JButton("Verifică răspunsul");
    private final JButton nextButton = new JButton("Următoarea întrebare");
    private final JButton restartButton = new JButton("Începe quiz nou");
    private final JButton clearHistoryButton = new JButton("Șterge istoricul");

    private final DefaultTableModel resultsModel = new DefaultTableModel(
            new String[]{"Data și ora", "Utilizator", "Scor", "Procent"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public QuizModule() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        initQuestions();
        initUI();
        loadResultsFromFile();
        startNewQuiz();
    }

   @Override
    public String getTitle() {
        return "Quiz & Autoevaluare (W1–W7)";
    }

    @Override
    public String getWeekCode() {
        return "W1–W7";
    }

    @Override
    public JPanel getPanel() {
        return this;
    }

    private void initQuestions() {
        allQuestions.add(new Question(
                "W1 - Delay",
                "Ce exprimă formula L / R într-o rețea de calculatoare?",
                "Întârzierea de transmisie (d_trans)",
                "Întârzierea de propagare (d_prop)",
                "Întârzierea de procesare",
                "Timpul dus-întors (RTT)"
        ));
        allQuestions.add(new Question(
                "W2 - Encapsulation",
                "Care este overhead-ul fix total pentru un cadru Ethernet cu IPv4 (20 B) și TCP (20 B) + antet Eth/FCS (18 B)?",
                "58 octeți",
                "46 octeți",
                "40 octeți",
                "64 octeți"
        ));
        allQuestions.add(new Question(
                "W2 - Encapsulation",
                "Câți octeți ocupă un antet UDP standard?",
                "8 octeți",
                "20 octeți",
                "16 octeți",
                "14 octeți"
        ));
        allQuestions.add(new Question(
                "W3 - HTTP/HTTPS",
                "Ce metodă trebuie apelată pe HttpsURLConnection înainte de getCipherSuite() pentru a iniția handshake-ul TLS?",
                "getResponseCode()",
                "getHeaderFields()",
                "setReadTimeout()",
                "getOutputStream()"
        ));
        allQuestions.add(new Question(
                "W3 - HTTP/HTTPS",
                "Ce cod de stare HTTP indică faptul că cererea a reușit și resursa este returnată?",
                "200 OK",
                "301 Moved Permanently",
                "404 Not Found",
                "503 Service Unavailable"
        ));
        allQuestions.add(new Question(
                "W4 - DNS",
                "Ce tip de înregistrare DNS indică serverul de mail (mail exchange) pentru un domeniu?",
                "MX",
                "NS",
                "CNAME",
                "AAAA"
        ));
        allQuestions.add(new Question(
                "W5 - SMTP",
                "Conform RFC 5321, cum se recunoaște ultima linie dintr-un răspuns SMTP multi-linie?",
                "Are caracterul spațiu (' ') pe poziția 4 (index 3)",
                "Are caracterul cratimă ('-') pe poziția 4 (index 3)",
                "Se termină cu punct și virgulă (';')",
                "Are codul 999 la începutul liniei"
        ));
        allQuestions.add(new Question(
                "W6 - TCP States",
                "În ce stare intră un client TCP după ce trimite segmentul SYN în cadrul 3-way handshake?",
                "SYN_SENT",
                "SYN_RCVD",
                "ESTABLISHED",
                "TIME_WAIT"
        ));
        allQuestions.add(new Question(
                "W6 - TCP States",
                "Ce stare așteaptă intervalul 2MSL înainte de revenirea completă în CLOSED?",
                "TIME_WAIT",
                "CLOSE_WAIT",
                "FIN_WAIT_1",
                "LAST_ACK"
        ));
        allQuestions.add(new Question(
                "W7 - Sockets",
                "Ce clasă Java este recomandată pentru a rula operații de rețea fără a bloca interfața Swing (EDT)?",
                "SwingWorker",
                "BufferedReader",
                "GridLayout",
                "StringBuilder"
        ));
    }

    private void initUI() {
        // --- Zona de sus: Nume utilizator + progres ---
        JPanel topPanel = new JPanel(new BorderLayout(10, 6));

        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        JLabel titleLabel = new JLabel("Quiz Protocoale de Rețea (W1–W7)");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        userPanel.add(titleLabel);
        userPanel.add(Box.createHorizontalStrut(20));
        userPanel.add(new JLabel("Nume utilizator:"));
        userField.setText("Student");
        userPanel.add(userField);

        JPanel statusPanel = new JPanel(new BorderLayout());
        topicLabel.setFont(new Font("SansSerif", Font.ITALIC, 12));
        progressLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusPanel.add(topicLabel, BorderLayout.WEST);
        statusPanel.add(progressLabel, BorderLayout.EAST);

        topPanel.add(userPanel, BorderLayout.NORTH);
        topPanel.add(statusPanel, BorderLayout.SOUTH);

        // --- Zona centrală: Întrebare + opțiuni + butoane ---
        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));
        centerPanel.setBorder(BorderFactory.createTitledBorder("Întrebare curentă"));

        questionArea.setWrapStyleWord(true);
        questionArea.setLineWrap(true);
        questionArea.setEditable(false);
        questionArea.setFont(new Font("SansSerif", Font.BOLD, 14));
        questionArea.setBackground(getBackground());
        questionArea.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        centerPanel.add(questionArea, BorderLayout.NORTH);

        JPanel optionsPanel = new JPanel(new GridLayout(4, 1, 6, 6));
        for (int i = 0; i < 4; i++) {
            optionButtons[i] = new JRadioButton();
            optionButtons[i].setFont(new Font("SansSerif", Font.PLAIN, 13));
            optionsGroup.add(optionButtons[i]);
            optionsPanel.add(optionButtons[i]);
        }
        centerPanel.add(optionsPanel, BorderLayout.CENTER);

        JPanel controlPanel = new JPanel(new BorderLayout(6, 6));
        feedbackLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        controlPanel.add(feedbackLabel, BorderLayout.NORTH);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttonsPanel.add(submitButton);
        buttonsPanel.add(nextButton);
        buttonsPanel.add(restartButton);
        controlPanel.add(buttonsPanel, BorderLayout.SOUTH);

        centerPanel.add(controlPanel, BorderLayout.SOUTH);

        // --- Zona de jos: Tabel cu istoricul rezultatelor ---
        JPanel historyPanel = new JPanel(new BorderLayout(6, 6));
        historyPanel.setBorder(BorderFactory.createTitledBorder("Rezultate salvate (quiz_results.csv)"));

        JTable resultsTable = new JTable(resultsModel);
        resultsTable.setRowHeight(22);
        JScrollPane scrollPane = new JScrollPane(resultsTable);
        scrollPane.setPreferredSize(new Dimension(550, 140));
        historyPanel.add(scrollPane, BorderLayout.CENTER);

        JPanel historyBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        historyBottom.add(clearHistoryButton);
        historyPanel.add(historyBottom, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(historyPanel, BorderLayout.SOUTH);

        // Acțiuni butoane
        submitButton.addActionListener(e -> checkAnswer());
        nextButton.addActionListener(e -> goToNextQuestion());
        restartButton.addActionListener(e -> startNewQuiz());
        clearHistoryButton.addActionListener(e -> clearHistory());
    }

    private void startNewQuiz() {
        sessionQuestions = new ArrayList<>(allQuestions);
        Collections.shuffle(sessionQuestions);
        currentIndex = 0;
        score = 0;
        answeredCurrent = false;
        showCurrentQuestion();
    }

    private void showCurrentQuestion() {
        if (currentIndex >= sessionQuestions.size()) {
            finishQuiz();
            return;
        }

        Question q = sessionQuestions.get(currentIndex);
        topicLabel.setText("Modul: " + q.topic);
        progressLabel.setText("Întrebarea " + (currentIndex + 1) + " / " + sessionQuestions.size() + " | Scor: " + score);
        questionArea.setText(q.text);

        List<String> shuffledOptions = new ArrayList<>(q.options);
        Collections.shuffle(shuffledOptions);

        optionsGroup.clearSelection();
        for (int i = 0; i < 4; i++) {
            optionButtons[i].setText(shuffledOptions.get(i));
            optionButtons[i].setEnabled(true);
        }

        feedbackLabel.setText("Alege o variantă și apasă «Verifică răspunsul».");
        feedbackLabel.setForeground(Color.DARK_GRAY);
        submitButton.setEnabled(true);
        nextButton.setEnabled(false);
        answeredCurrent = false;
    }

    private void checkAnswer() {
        if (answeredCurrent || currentIndex >= sessionQuestions.size()) {
            return;
        }

        String selected = null;
        for (JRadioButton btn : optionButtons) {
            if (btn.isSelected()) {
                selected = btn.getText();
                break;
            }
        }

        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Selectează o variantă de răspuns!", "Atenție", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Question q = sessionQuestions.get(currentIndex);
        answeredCurrent = true;
        for (JRadioButton btn : optionButtons) {
            btn.setEnabled(false);
        }

        if (selected.equals(q.correctAnswer)) {
            score++;
            feedbackLabel.setText("Corect!");
            feedbackLabel.setForeground(new Color(0, 128, 0));
        } else {
            feedbackLabel.setText("Greșit. Răspunsul corect este: " + q.correctAnswer);
            feedbackLabel.setForeground(new Color(180, 0, 0));
        }

        progressLabel.setText("Întrebarea " + (currentIndex + 1) + " / " + sessionQuestions.size() + " | Scor: " + score);
        submitButton.setEnabled(false);
        nextButton.setEnabled(true);
    }

    private void goToNextQuestion() {
        currentIndex++;
        showCurrentQuestion();
    }

    private void finishQuiz() {
        int total = sessionQuestions.size();
        int percent = (total > 0) ? (int) Math.round((score * 100.0) / total) : 0;

        topicLabel.setText("Quiz finalizat");
        questionArea.setText("Ai terminat testul! Scor final: " + score + " / " + total + " (" + percent + "%).");
        feedbackLabel.setText("Rezultatul a fost salvat automat în quiz_results.csv.");
        feedbackLabel.setForeground(new Color(0, 90, 160));

        for (JRadioButton btn : optionButtons) {
            btn.setText("-");
            btn.setEnabled(false);
        }
        submitButton.setEnabled(false);
        nextButton.setEnabled(false);

        saveResultToFile(score, total);
    }

    private void saveResultToFile(int finalScore, int total) {
        String user = userField.getText().trim();
        if (user.isEmpty()) {
            user = "Anonim";
        }
        user = user.replace(",", " ");

        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        int percent = (total > 0) ? (int) Math.round((finalScore * 100.0) / total) : 0;
        String line = timestamp + "," + user + "," + finalScore + "/" + total + "," + percent + "%";

        try (BufferedWriter writer = Files.newBufferedWriter(
                RESULTS_FILE, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(line);
            writer.newLine();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Nu s-a putut salva rezultatul: " + ex.getMessage(),
                    "Eroare fișier", JOptionPane.ERROR_MESSAGE);
        }

        resultsModel.insertRow(0, new Object[]{timestamp, user, finalScore + "/" + total, percent + "%"});
    }

    private void loadResultsFromFile() {
        resultsModel.setRowCount(0);
        if (!Files.exists(RESULTS_FILE)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(RESULTS_FILE, StandardCharsets.UTF_8);
            for (int i = lines.size() - 1; i >= 0; i--) {
                String[] parts = lines.get(i).split(",");
                if (parts.length == 4) {
                    resultsModel.addRow(parts);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private void clearHistory() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Sigur vrei să ștergi toate rezultatele salvate?",
                "Confirmare",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            Files.deleteIfExists(RESULTS_FILE);
            resultsModel.setRowCount(0);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Nu s-a putut șterge fișierul: " + ex.getMessage(),
                    "Eroare fișier", JOptionPane.ERROR_MESSAGE);
        }
    }
}