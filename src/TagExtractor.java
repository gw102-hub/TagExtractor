import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.List;

public class TagExtractor extends JFrame {

    private JLabel fileLabel;
    private JTextArea tagsArea;
    private JButton loadStopWordsBtn;
    private JButton loadFileBtn;
    private JButton saveBtn;

    private Set<String> stopWords = new HashSet<>();
    private Map<String, Integer> tagFrequency = new TreeMap<>();
    private File currentTextFile;

    public TagExtractor() {
        setTitle("Tag / Keyword Extractor");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 550);
        setLocationRelativeTo(null);
        buildUI();
        setVisible(true);
    }

    private void buildUI() {
        JPanel topPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));

        fileLabel = new JLabel("No file selected.");
        fileLabel.setFont(new Font("SansSerif", Font.ITALIC, 13));
        topPanel.add(fileLabel);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        loadStopWordsBtn = new JButton("Load Stop Words File…");
        loadFileBtn      = new JButton("Load Text File & Extract Tags…");
        saveBtn          = new JButton("Save Tags to File…");
        saveBtn.setEnabled(false);

        btnPanel.add(loadStopWordsBtn);
        btnPanel.add(loadFileBtn);
        btnPanel.add(saveBtn);
        topPanel.add(btnPanel);

        JLabel hint = new JLabel("  (Load a stop-words file first, then load the text file.)");
        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        hint.setForeground(Color.DARK_GRAY);
        topPanel.add(hint);

        add(topPanel, BorderLayout.NORTH);

        tagsArea = new JTextArea();
        tagsArea.setEditable(false);
        tagsArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(tagsArea);
        scroll.setBorder(BorderFactory.createTitledBorder("Extracted Tags (word : frequency)"));
        add(scroll, BorderLayout.CENTER);

        loadStopWordsBtn.addActionListener(e -> loadStopWords());
        loadFileBtn.addActionListener(e -> loadAndExtract());
        saveBtn.addActionListener(e -> saveTags());
    }

    private void loadStopWords() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Select Stop Words File");
        fc.setFileFilter(new FileNameExtensionFilter("Text Files (*.txt)", "txt"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File f = fc.getSelectedFile();
        stopWords.clear();
        try (Scanner sc = new Scanner(f)) {
            while (sc.hasNextLine()) {
                String word = sc.nextLine().trim().toLowerCase();
                if (!word.isEmpty()) stopWords.add(word);
            }
            JOptionPane.showMessageDialog(this,
                    stopWords.size() + " stop words loaded from:\n" + f.getName(),
                    "Stop Words Loaded", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error reading stop words file:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAndExtract() {
        if (stopWords.isEmpty()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "No stop words loaded. Tags will include all words.\nContinue anyway?",
                    "No Stop Words", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) return;
        }

        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Select Text File to Extract Tags From");
        fc.setFileFilter(new FileNameExtensionFilter("Text Files (*.txt)", "txt"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        currentTextFile = fc.getSelectedFile();
        fileLabel.setText("Scanning: " + currentTextFile.getAbsolutePath());

        tagFrequency.clear();

        try (Scanner sc = new Scanner(currentTextFile)) {
            while (sc.hasNext()) {
                String raw = sc.next();
                String word = raw.replaceAll("[^a-zA-Z]", "").toLowerCase();
                if (!word.isEmpty() && !stopWords.contains(word)) {
                    tagFrequency.merge(word, 1, Integer::sum);
                }
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error reading file:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        displayTags();
        saveBtn.setEnabled(!tagFrequency.isEmpty());
    }

    private void displayTags() {
        if (tagFrequency.isEmpty()) {
            tagsArea.setText("No tags found.");
            return;
        }

        List<Map.Entry<String, Integer>> entries = new ArrayList<>(tagFrequency.entrySet());
        entries.sort((a, b) -> {
            int cmp = b.getValue().compareTo(a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
        });

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-30s %s%n", "WORD", "FREQUENCY"));
        sb.append("-".repeat(40)).append("\n");
        for (Map.Entry<String, Integer> e : entries) {
            sb.append(String.format("%-30s %d%n", e.getKey(), e.getValue()));
        }
        sb.append("\nTotal unique tags: ").append(tagFrequency.size());
        tagsArea.setText(sb.toString());
        tagsArea.setCaretPosition(0);
    }

    private void saveTags() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Tags File");
        fc.setSelectedFile(new File("tags_output_Oliver.txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File out = fc.getSelectedFile();
        try (PrintWriter pw = new PrintWriter(new FileWriter(out))) {
            pw.println("Tags extracted from: " + (currentTextFile != null ? currentTextFile.getName() : "unknown"));
            pw.println("Stop words file used: " + stopWords.size() + " words");
            pw.println();
            pw.printf("%-30s %s%n", "WORD", "FREQUENCY");
            pw.println("-".repeat(40));

            List<Map.Entry<String, Integer>> entries = new ArrayList<>(tagFrequency.entrySet());
            entries.sort((a, b) -> {
                int cmp = b.getValue().compareTo(a.getValue());
                return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
            });
            for (Map.Entry<String, Integer> e : entries) {
                pw.printf("%-30s %d%n", e.getKey(), e.getValue());
            }
            pw.println();
            pw.println("Total unique tags: " + tagFrequency.size());

            JOptionPane.showMessageDialog(this, "Tags saved to:\n" + out.getAbsolutePath(),
                    "Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error saving file:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(TagExtractor::new);
    }
}