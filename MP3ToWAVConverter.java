import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;

public class MP3ToWAVConverter extends JFrame {

```
private JTextField inputFileField;
private JTextField outputFileField;
private JButton inputBrowseButton;
private JButton outputBrowseButton;
private JButton convertButton;
private JProgressBar progressBar;
private JTextArea logArea;
private JLabel statusLabel;

public MP3ToWAVConverter() {
    setTitle("MP3 to WAV Converter");
    setSize(700, 500);
    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    setLocationRelativeTo(null);
    
    initComponents();
}

private void initComponents() {
    JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
    mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
    
    // Top Panel - File Selection
    JPanel filePanel = new JPanel(new GridBagLayout());
    filePanel.setBorder(BorderFactory.createTitledBorder("File Selection"));
    GridBagConstraints gbc = new GridBagConstraints();
    gbc.fill = GridBagConstraints.HORIZONTAL;
    gbc.insets = new Insets(5, 5, 5, 5);
    
    // Input file
    gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
    filePanel.add(new JLabel("Input MP3:"), gbc);
    
    gbc.gridx = 1; gbc.weightx = 1;
    inputFileField = new JTextField();
    filePanel.add(inputFileField, gbc);
    
    gbc.gridx = 2; gbc.weightx = 0;
    inputBrowseButton = new JButton("Browse");
    inputBrowseButton.addActionListener(e -> browseInputFile());
    filePanel.add(inputBrowseButton, gbc);
    
    // Output file
    gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
    filePanel.add(new JLabel("Output WAV:"), gbc);
    
    gbc.gridx = 1; gbc.weightx = 1;
    outputFileField = new JTextField();
    filePanel.add(outputFileField, gbc);
    
    gbc.gridx = 2; gbc.weightx = 0;
    outputBrowseButton = new JButton("Browse");
    outputBrowseButton.addActionListener(e -> browseOutputFile());
    filePanel.add(outputBrowseButton, gbc);
    
    mainPanel.add(filePanel, BorderLayout.NORTH);
    
    // Center Panel - Log Area
    JPanel centerPanel = new JPanel(new BorderLayout(5, 5));
    centerPanel.setBorder(BorderFactory.createTitledBorder("Conversion Log"));
    
    logArea = new JTextArea();
    logArea.setEditable(false);
    logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
    JScrollPane scrollPane = new JScrollPane(logArea);
    centerPanel.add(scrollPane, BorderLayout.CENTER);
    
    mainPanel.add(centerPanel, BorderLayout.CENTER);
    
    // Bottom Panel - Progress and Convert Button
    JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
    
    JPanel progressPanel = new JPanel(new BorderLayout(5, 5));
    statusLabel = new JLabel("Ready");
    progressPanel.add(statusLabel, BorderLayout.NORTH);
    
    progressBar = new JProgressBar();
    progressBar.setStringPainted(true);
    progressPanel.add(progressBar, BorderLayout.CENTER);
    
    bottomPanel.add(progressPanel, BorderLayout.CENTER);
    
    convertButton = new JButton("Convert MP3 to WAV");
    convertButton.setFont(new Font("Arial", Font.BOLD, 14));
    convertButton.setPreferredSize(new Dimension(200, 40));
    convertButton.addActionListener(e -> startConversion());
    bottomPanel.add(convertButton, BorderLayout.EAST);
    
    mainPanel.add(bottomPanel, BorderLayout.SOUTH);
    
    add(mainPanel);
}

private void browseInputFile() {
    JFileChooser fileChooser = new JFileChooser();
    fileChooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
        public boolean accept(File f) {
            return f.isDirectory() || f.getName().toLowerCase().endsWith(".mp3");
        }
        public String getDescription() {
            return "MP3 Files (*.mp3)";
        }
    });
    
    int result = fileChooser.showOpenDialog(this);
    if (result == JFileChooser.APPROVE_OPTION) {
        File selectedFile = fileChooser.getSelectedFile();
        inputFileField.setText(selectedFile.getAbsolutePath());
        
        // Auto-suggest output filename
        if (outputFileField.getText().isEmpty()) {
            String outputPath = selectedFile.getAbsolutePath().replaceAll("\\.mp3$", ".wav");
            outputFileField.setText(outputPath);
        }
    }
}

private void browseOutputFile() {
    JFileChooser fileChooser = new JFileChooser();
    fileChooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
        public boolean accept(File f) {
            return f.isDirectory() || f.getName().toLowerCase().endsWith(".wav");
        }
        public String getDescription() {
            return "WAV Files (*.wav)";
        }
    });
    
    int result = fileChooser.showSaveDialog(this);
    if (result == JFileChooser.APPROVE_OPTION) {
        File selectedFile = fileChooser.getSelectedFile();
        String path = selectedFile.getAbsolutePath();
        if (!path.toLowerCase().endsWith(".wav")) {
            path += ".wav";
        }
        outputFileField.setText(path);
    }
}

private void startConversion() {
    String inputPath = inputFileField.getText().trim();
    String outputPath = outputFileField.getText().trim();
    
    if (inputPath.isEmpty() || outputPath.isEmpty()) {
        JOptionPane.showMessageDialog(this, 
            "Please select both input and output files.", 
            "Missing Files", 
            JOptionPane.WARNING_MESSAGE);
        return;
    }
    
    File inputFile = new File(inputPath);
    if (!inputFile.exists()) {
        JOptionPane.showMessageDialog(this, 
            "Input file does not exist.", 
            "File Not Found", 
            JOptionPane.ERROR_MESSAGE);
        return;
    }
    
    // Disable UI during conversion
    setUIEnabled(false);
    logArea.setText("");
    progressBar.setValue(0);
    statusLabel.setText("Converting...");
    
    // Run conversion in background thread
    SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
        @Override
        protected Void doInBackground() throws Exception {
            try {
                convertMP3ToWAV(inputPath, outputPath);
            } catch (Exception e) {
                throw e;
            }
            return null;
        }
        
        @Override
        protected void process(java.util.List<String> chunks) {
            for (String message : chunks) {
                logArea.append(message + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            }
        }
        
        @Override
        protected void done() {
            try {
                get();
                progressBar.setValue(100);
                statusLabel.setText("Conversion completed successfully!");
                JOptionPane.showMessageDialog(MP3ToWAVConverter.this,
                    "Conversion completed successfully!\nOutput: " + outputPath,
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                progressBar.setValue(0);
                statusLabel.setText("Conversion failed!");
                publish("ERROR: " + e.getMessage());
                JOptionPane.showMessageDialog(MP3ToWAVConverter.this,
                    "Conversion failed: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
            setUIEnabled(true);
        }
    };
    
    worker.execute();
}

private void convertMP3ToWAV(String mp3FilePath, String wavFilePath) throws Exception {
    FileInputStream fis = new FileInputStream(mp3FilePath);
    Bitstream bitstream = new Bitstream(fis);
    Decoder decoder = new Decoder();

    publish("Reading MP3 file: " + mp3FilePath);
    
    // Read first frame to get audio format information
    Header header = bitstream.readFrame();
    if (header == null) {
        throw new Exception("Invalid MP3 file");
    }

    int channels = (header.mode() == Header.SINGLE_CHANNEL) ? 1 : 2;
    float sampleRate = header.frequency();
    
    publish("Sample Rate: " + sampleRate + " Hz");
    publish("Channels: " + channels);
    publish("Decoding MP3...");
    
    SwingUtilities.invokeLater(() -> progressBar.setValue(25));
    
    // Decode MP3 to PCM
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    
    do {
        SampleBuffer output = (SampleBuffer) decoder.decodeFrame(header, bitstream);
        
        if (output != null) {
            short[] pcm = output.getBuffer();
            for (int i = 0; i < output.getBufferLength(); i++) {
                baos.write(pcm[i] & 0xff);
                baos.write((pcm[i] >> 8) & 0xff);
            }
        }
        
        bitstream.closeFrame();
        header = bitstream.readFrame();
    } while (header != null);

    bitstream.close();
    fis.close();

    SwingUtilities.invokeLater(() -> progressBar.setValue(75));
    publish("Writing WAV file...");
    
    // Convert PCM data to WAV
    byte[] pcmData = baos.toByteArray();
    
    AudioFormat audioFormat = new AudioFormat(
        sampleRate,
        16,
        channels,
        true,
        false
    );

    ByteArrayInputStream bais = new ByteArrayInputStream(pcmData);
    AudioInputStream audioInputStream = new AudioInputStream(
        bais,
        audioFormat,
        pcmData.length / audioFormat.getFrameSize()
    );

    File wavFile = new File(wavFilePath);
    AudioSystem.write(audioInputStream, AudioFileFormat.Type.WAVE, wavFile);
    
    audioInputStream.close();
    bais.close();
    
    publish("Output file: " + wavFile.getAbsolutePath());
    publish("File size: " + (wavFile.length() / 1024) + " KB");
}

private void publish(String message) {
    SwingUtilities.invokeLater(() -> {
        logArea.append(message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    });
}

private void setUIEnabled(boolean enabled) {
    inputBrowseButton.setEnabled(enabled);
    outputBrowseButton.setEnabled(enabled);
    convertButton.setEnabled(enabled);
    inputFileField.setEnabled(enabled);
    outputFileField.setEnabled(enabled);
}

public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        MP3ToWAVConverter converter = new MP3ToWAVConverter();
        converter.setVisible(true);
    });
}
```

}
