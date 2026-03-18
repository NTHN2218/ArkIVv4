/*
 * ArkIVv4 - New Features over Ver3
 *
 * 1. Multi-line Input Support:
 *      - Pressing Enter adds a new main task (same as before).
 *      - Pressing Shift+Enter creates a new line within the input field.
 *
 * 2. Auto-Resizing Input Box:
 *      - The input field dynamically adjusts its height
 *        based on the number of lines typed.
 *      - Prevents cramped text entry for longer tasks.
 *
 * 3. Improved Task Editing:
 *      - Edit dialogs also support multi-line input.
 *      - Shift+Enter works here too for line breaks.
 *      - Task text areas resize automatically when edited.
 */

// ArkIVv4 - Includes shift+enter new line support, auto-resizing text areas, and disables text wrapping on resize

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.security.*;
import java.security.spec.KeySpec;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.util.*;
import java.util.List;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.DefaultCaret;
import javax.swing.Timer;



public class ArkIVv4 {
    private JFrame frame;
    private JPanel taskPanel;
    private JTextField inputField;
    private int taskCounter = 1;
    private final String FILE_NAME = "data_4.txt";

    private static final String SECRET_KEY = "dataEncryptKey15";
    private static final String SALT = "dataEncryptSalt7";
    private static final String IV = "dataEncryptIV328";
    private JTextArea inputArea;


    private Map<Integer, TaskItem> idToTaskMap = new HashMap<>();
    private List<TaskItem> allTasks = new ArrayList<>();

    private TaskItem selectedTask = null;

    public ArkIVv4() {
        frame = new JFrame("Task Manager");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 800);
        frame.setLayout(new BorderLayout());
        frame.setLocationRelativeTo(null);
        //frame.setResizable(false);

        taskPanel = new JPanel();
        taskPanel.setLayout(new BoxLayout(taskPanel, BoxLayout.Y_AXIS));

        JScrollPane scrollPane = new JScrollPane(taskPanel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.getVerticalScrollBar().setUnitIncrement(35);
        scrollPane.getViewport().setBackground(new Color(245, 245, 245));
        frame.add(scrollPane, BorderLayout.CENTER);

// ====== REPLACE THIS ENTIRE SECTION ======
        JTextArea inputArea = new JTextArea(3, 30); // Start with 3 visible rows
        inputArea.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        inputArea.setLineWrap(true);
        inputArea.setWrapStyleWord(true);
        inputArea.setMargin(new Insets(8, 8, 8, 8)); // Padding inside text area

// Set up scroll pane
        JScrollPane inputScroll = new JScrollPane(inputArea);
        inputScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        inputScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        inputScroll.setPreferredSize(new Dimension(700, 120)); // Fixed initial size

// Auto-grow implementation
        inputArea.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                adjustTextAreaHeight();
            }

            public void removeUpdate(DocumentEvent e) {
                adjustTextAreaHeight();
            }

            public void changedUpdate(DocumentEvent e) {
                adjustTextAreaHeight();
            }

            private void adjustTextAreaHeight() {
                int rows = inputArea.getLineCount();
                if (rows > inputArea.getRows()) {
                    inputArea.setRows(Math.min(rows, 10)); // Max 10 visible rows
                    inputScroll.revalidate();
                }
            }
        });

// Key bindings for Shift+Enter (new line) and Enter (submit)
        InputMap im = inputArea.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap am = inputArea.getActionMap();

// SHIFT + ENTER → New Line
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK), "insert-newline");
        am.put("insert-newline", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int caretPos = inputArea.getCaretPosition();
                String text = inputArea.getText();
                inputArea.setText(text.substring(0, caretPos) + "\n" + text.substring(caretPos));
                inputArea.setCaretPosition(caretPos + 1); // Move cursor to new line
            }
        });

// ENTER → Submit Note
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "submit-note");
        am.put("submit-note", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                createTask(); // Your existing task creation method
            }
        });
// ====== END OF REPLACEMENT ======

        {


            frame.add(inputScroll, BorderLayout.SOUTH);

            loadTasks();
            frame.setVisible(true);
        }}

    private void createTask() {
        JTextArea inputArea = (JTextArea) ((JViewport)((JScrollPane)frame.getContentPane().getComponent(1)).getComponent(0)).getComponent(0);
        String text = inputArea.getText().trim();
        if (!text.isEmpty()) {
            addTaskFromInput(text);
            inputArea.setText("");
        }
    }


    private void addTaskFromInput(String text) {
        text = text.trim();
        if (!text.isEmpty()) {
            TaskItem task;
            if (selectedTask != null && !selectedTask.isSubtask()) {
                task = new TaskItem(taskCounter++, text, false, true, false, selectedTask.getId());
            } else {
                task = new TaskItem(taskCounter++, text, false, false, false, -1);
            }
            idToTaskMap.put(task.getId(), task);
            allTasks.add(task);
            taskPanel.add(task);
            taskPanel.revalidate();
            saveTasks();
        }
    }

    private void loadTasks() {
        File file = new File(FILE_NAME);
        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                StringBuilder encryptedBuilder = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    encryptedBuilder.append(line).append("\n");
                }

                String decryptedData = decrypt(encryptedBuilder.toString());
                BufferedReader dataReader = new BufferedReader(new StringReader(decryptedData));
                String dataLine;
                while ((dataLine = dataReader.readLine()) != null) {
                    String[] parts = dataLine.split("\\|", 6);
                    if (parts.length == 6) {
                        int id = Integer.parseInt(parts[0]);
                        int parentId = Integer.parseInt(parts[1]);

                        // Restore original pipes in text and line breaks
                        String text = parts[2].replace("%%PIPE_ESCAPE%%", "|") // Replace escape sequence with pipe
                                .replace("\\n", "\n"); // Restore line breaks

                        boolean done = parts[3].equals("1");
                        boolean isSubtask = parts[4].equals("1");
                        boolean isCollapsed = parts[5].equals("1");

                        taskCounter = Math.max(taskCounter, id + 1);
                        TaskItem task = new TaskItem(id, text, done, isSubtask, isCollapsed, parentId);
                        idToTaskMap.put(id, task);
                        allTasks.add(task);
                    }
                }

                // Separate main tasks and subtasks
                List<TaskItem> mainTasks = new ArrayList<>();
                for (TaskItem task : allTasks) {
                    if (!task.isSubtask()) {
                        mainTasks.add(task);
                        taskPanel.add(task); // Add at bottom, preserves order
                    }
                }

                // Now show subtasks after main tasks are added
                for (TaskItem task : mainTasks) {
                    if (!task.isCollapsed()) {
                        showSubtasks(task);
                    }
                }

            } catch (Exception e) {
                JOptionPane.showMessageDialog(frame, "Error loading tasks (decryption failed)");
                e.printStackTrace(); // Print stack trace for debugging
            }
        }
    }



    private void saveTasks() {
        try {
            StringBuilder plainBuilder = new StringBuilder();
            for (TaskItem t : allTasks) {
                // Escape pipes in task text before saving
                String escapedText = t.getRawText().replace("|", "%%PIPE_ESCAPE%%")
                        .replace("\n", "\\n"); // Replace line breaks with a placeholder

                plainBuilder.append(t.getId()).append("|")
                        .append(t.getParentId()).append("|")
                        .append(escapedText) // Use the escaped text
                        .append("|")
                        .append(t.isDone() ? "1" : "0").append("|")
                        .append(t.isSubtask() ? "1" : "0").append("|")
                        .append(t.isCollapsed() ? "1" : "0").append("\n");
            }

            String encryptedText = encrypt(plainBuilder.toString());
            try (PrintWriter writer = new PrintWriter(new FileWriter(FILE_NAME))) {
                writer.print(encryptedText);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(frame, "Error saving tasks (encryption failed)");
        }
    }



    private void hideSubtasks(TaskItem parent) {
        for (TaskItem task : allTasks) {
            if (task.isSubtask() && task.getParentId() == parent.getId()) {
                taskPanel.remove(task);
            }
        }
        taskPanel.revalidate();
        taskPanel.repaint();
    }

    private void showSubtasks(TaskItem parent) {
        int parentIndex = taskPanel.getComponentZOrder(parent);

        // Collect all subtasks of this parent
        List<TaskItem> subtasks = new ArrayList<>();
        for (TaskItem task : allTasks) {
            if (task.isSubtask() && task.getParentId() == parent.getId()) {
                subtasks.add(task);
            }
        }

        // Sort by ID ascending to restore original order
        subtasks.sort(Comparator.comparingInt(TaskItem::getId));

        // Add them just after the parent
        for (int i = 0; i < subtasks.size(); i++) {
            taskPanel.add(subtasks.get(i), parentIndex + i + 1);
        }

        taskPanel.revalidate();
        taskPanel.repaint();
    }

    private String encrypt(String plainText) throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec spec = new PBEKeySpec(SECRET_KEY.toCharArray(), SALT.getBytes(), 65536, 256);
        SecretKey tmp = factory.generateSecret(spec);
        SecretKeySpec secretKey = new SecretKeySpec(tmp.getEncoded(), "AES");
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        IvParameterSpec ivspec = new IvParameterSpec(IV.getBytes());
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivspec);
        byte[] encrypted = cipher.doFinal(plainText.getBytes("UTF-8"));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    private String decrypt(String encryptedText) throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec spec = new PBEKeySpec(SECRET_KEY.toCharArray(), SALT.getBytes(), 65536, 256);
        SecretKey tmp = factory.generateSecret(spec);
        SecretKeySpec secretKey = new SecretKeySpec(tmp.getEncoded(), "AES");
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        IvParameterSpec ivspec = new IvParameterSpec(IV.getBytes());
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivspec);
        byte[] decodedEncrypted = Base64.getMimeDecoder().decode(encryptedText);
        byte[] decrypted = cipher.doFinal(decodedEncrypted);
        return new String(decrypted, "UTF-8");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ArkIVv4::new);
    }

    private class TaskItem extends JPanel {
        private int id;
        private int parentId;
        private boolean isSubtask;
        private boolean isCollapsed;
        private JCheckBox checkBox;
        private JTextArea textArea;

        public TaskItem(int id, String text, boolean done, boolean isSubtask, boolean isCollapsed, int parentId) {
            this.id = id;
            this.parentId = parentId;
            this.isSubtask = isSubtask;
            this.isCollapsed = isCollapsed;

            setLayout(new BorderLayout());
            setBackground(isSubtask ? new Color(240, 240, 240) : Color.WHITE);
            setBorder(isSubtask ? BorderFactory.createMatteBorder(5, 30, 2, 30, Color.LIGHT_GRAY)
                    : BorderFactory.createMatteBorder(1, 0, isCollapsed ? 20 : 0, 0, Color.LIGHT_GRAY));
            setOpaque(true);
            setAlignmentX(Component.LEFT_ALIGNMENT);

            checkBox = new JCheckBox();
            checkBox.setPreferredSize(new Dimension(30, 30));
            checkBox.setSelected(done);
            checkBox.addActionListener(e -> toggleDone());

            textArea = new JTextArea(text) {
                @Override
                public Dimension getPreferredSize() {
                    Dimension d = super.getPreferredSize();
                    int minHeight = 80;
                    if (d.height < minHeight) d.height = minHeight;
                    return d;
                }
            };
            textArea.setFont(new Font("Segoe UI", Font.PLAIN, 20));
            textArea.setLineWrap(true);
            textArea.setWrapStyleWord(true);
            textArea.setEditable(false);
            textArea.setOpaque(false);
            textArea.setBorder(null);

            if (done) {
                textArea.setForeground(Color.GRAY);
                textArea.setText(text.replaceAll(".", "̶$0"));
            }

            JPanel leftPanel = new JPanel(new BorderLayout());
            leftPanel.setOpaque(false);
            leftPanel.add(checkBox, BorderLayout.WEST);
            leftPanel.add(textArea, BorderLayout.CENTER);

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            buttonPanel.setOpaque(false);

            JButton editButton = new JButton("Edit");
            editButton.addActionListener(e -> editTask());

            JButton deleteButton = new JButton("Delete");
            deleteButton.addActionListener(e -> confirmDeleteTask());

            buttonPanel.add(editButton);
            buttonPanel.add(deleteButton);

            if (!isSubtask) {
                JButton createSubtaskButton = new JButton("Create Subtask");
                createSubtaskButton.addActionListener(e -> createSubtask());
                buttonPanel.add(createSubtaskButton);

                addMouseListener(new MouseAdapter() {
                    public void mousePressed(MouseEvent e) {
                        if (SwingUtilities.isRightMouseButton(e)) {
                            TaskItem.this.isCollapsed = !TaskItem.this.isCollapsed;
                            TaskItem.this.setBorder(BorderFactory.createMatteBorder(1, 0, TaskItem.this.isCollapsed ? 20 : 0, 0, Color.LIGHT_GRAY));
                            if (TaskItem.this.isCollapsed) hideSubtasks(TaskItem.this);
                            else showSubtasks(TaskItem.this);
                            saveTasks();
                        } else {
                            selectedTask = TaskItem.this;
                        }
                    }
                });
            } else {
                addMouseListener(new MouseAdapter() {
                    public void mousePressed(MouseEvent e) {
                        selectedTask = TaskItem.this;
                    }
                });
            }

            add(leftPanel, BorderLayout.CENTER);
            add(buttonPanel, BorderLayout.EAST);
        }

        public int getId() { return id; }
        public int getParentId() { return parentId; }
        public boolean isSubtask() { return isSubtask; }
        public boolean isCollapsed() { return isCollapsed; }
        public boolean isDone() { return checkBox.isSelected(); }
        public String getRawText() { return textArea.getText().replaceAll("\\u0336", ""); }

        private void toggleDone() {
            if (checkBox.isSelected()) {
                textArea.setText(getRawText().replaceAll(".", "̶$0"));
                textArea.setForeground(Color.GRAY);
            } else {
                textArea.setText(getRawText());
                textArea.setForeground(Color.BLACK);
            }
            saveTasks();
        }

        private void editTask() {
            JPanel panel = new JPanel(new BorderLayout());
            JTextArea field = new JTextArea(getRawText(), 3, 30);
            SwingUtilities.invokeLater(field::selectAll);

            // Auto-sizing
            field.setLineWrap(true);
            field.setWrapStyleWord(true);
            field.addPropertyChangeListener("font", evt -> {
                field.setSize(field.getPreferredSize());
                panel.revalidate();
            });

            // Auto-grow (no forced scrolling)
            field.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) {
                    adjustTextAreaHeight();
                    autoScrollIfAtEnd(field);
                }

                public void removeUpdate(DocumentEvent e) {
                    adjustTextAreaHeight();
                }

                public void changedUpdate(DocumentEvent e) {
                    adjustTextAreaHeight();
                }

                private void adjustTextAreaHeight() {
                    int rows = field.getLineCount();
                    if (rows > field.getRows()) {
                        field.setRows(Math.min(rows, 10));
                        panel.revalidate();
                    }
                }

                private void autoScrollIfAtEnd(JTextArea field) {
                    if (field.getCaretPosition() == field.getDocument().getLength()) {
                        SwingUtilities.invokeLater(() -> {
                            field.setCaretPosition(field.getDocument().getLength());
                        });
                    }
                }
            });

            // Improved key bindings
            InputMap im = field.getInputMap(JComponent.WHEN_FOCUSED);
            ActionMap am = field.getActionMap();

            // Shift+Enter now moves cursor to new line
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK), "insert-newline");
            am.put("insert-newline", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    int caretPos = field.getCaretPosition();
                    String text = field.getText();
                    field.setText(text.substring(0, caretPos) + "\n" + text.substring(caretPos));
                    field.setCaretPosition(caretPos + 1); // Move cursor to new line
                }
            });

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "submit-edit");
            am.put("submit-edit", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    String newText = field.getText().trim();
                    if (!newText.isEmpty()) {
                        textArea.setText(checkBox.isSelected() ? newText.replaceAll(".", "̶$0") : newText);
                        saveTasks();
                    }
                    ((JDialog) SwingUtilities.getWindowAncestor(panel)).dispose();
                }
            });

            // Scroll pane
            JScrollPane scrollPane = new JScrollPane(field);
            scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
            scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

            // UI styling
            panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            field.setFont(new Font("Segoe UI", Font.PLAIN, 20));
            field.setMargin(new Insets(10, 10, 10, 10));

            panel.add(new JLabel("Edit Task:"), BorderLayout.NORTH);
            panel.add(scrollPane, BorderLayout.CENTER);

            JDialog dialog = new JDialog(frame, "Edit Task", true);
            dialog.getContentPane().add(panel);
            dialog.pack();
            dialog.setMinimumSize(new Dimension(600, 200));
            dialog.setLocationRelativeTo(frame);
            dialog.setVisible(true);
        }






        private void confirmDeleteTask() {
            List<Component> toRemove = new ArrayList<>();
            toRemove.add(this); // Always remove the clicked task
            boolean hasSubtasks = false;

            if (!isSubtask) {
                // It's a main task, so find and mark its subtasks
                for (TaskItem task : allTasks) {
                    if (task.isSubtask() && task.getParentId() == this.id) {
                        toRemove.add(task);
                        hasSubtasks = true;
                    }
                }
            }

            String message = hasSubtasks ? "Delete this task and its subtasks?" : "Delete this task?";
            int choice = JOptionPane.showConfirmDialog(frame, message, "Confirm", JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                for (Component c : toRemove) {
                    taskPanel.remove(c);
                    allTasks.remove(c);
                }
                saveTasks();
                taskPanel.revalidate();
                taskPanel.repaint();
            }
        }

        private void createSubtask() {
            JPanel panel = new JPanel(new BorderLayout());
            JTextArea field = new JTextArea(3, 30); // Start with 3 visible rows
            JScrollPane scrollPane = new JScrollPane(field);
            panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            field.setFont(new Font("Segoe UI", Font.PLAIN, 20));
            field.setLineWrap(true);
            field.setWrapStyleWord(true);
            field.setMargin(new Insets(10, 10, 10, 10));

            // Auto-grow implementation
            field.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) {
                    adjustTextAreaHeight();
                }

                public void removeUpdate(DocumentEvent e) {
                    adjustTextAreaHeight();
                }

                public void changedUpdate(DocumentEvent e) {
                    adjustTextAreaHeight();
                }

                private void adjustTextAreaHeight() {
                    int rows = field.getLineCount();
                    if (rows > field.getRows()) {
                        field.setRows(Math.min(rows, 10)); // Max 10 visible rows
                        panel.revalidate();
                    }
                }
            });

            // Key bindings for Shift+Enter (new line) and Enter (submit)
            InputMap im = field.getInputMap(JComponent.WHEN_FOCUSED);
            ActionMap am = field.getActionMap();

            // SHIFT + ENTER → New Line
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK), "insert-newline");
            am.put("insert-newline", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int caretPos = field.getCaretPosition();
                    String text = field.getText();
                    field.setText(text.substring(0, caretPos) + "\n" + text.substring(caretPos));
                    field.setCaretPosition(caretPos + 1); // Move cursor to new line
                }
            });

            // ENTER → Create Subtask
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "submit-subtask");
            am.put("submit-subtask", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    String subtaskText = field.getText().trim();
                    if (!subtaskText.isEmpty()) {
                        ((JDialog) SwingUtilities.getWindowAncestor(panel)).dispose();
                        TaskItem subtask = new TaskItem(taskCounter++, subtaskText, false, true, false, getId());
                        idToTaskMap.put(subtask.getId(), subtask);
                        allTasks.add(subtask);

                        int insertIndex = -1;
                        for (int i = 0; i < taskPanel.getComponentCount(); i++) {
                            Component comp = taskPanel.getComponent(i);
                            if (comp == TaskItem.this) {
                                insertIndex = i;
                            } else if (insertIndex != -1 && comp instanceof TaskItem) {
                                TaskItem t = (TaskItem) comp;
                                if (!t.isSubtask() || t.getParentId() != TaskItem.this.id) break;
                                insertIndex = i;
                            }
                        }
                        taskPanel.add(subtask, insertIndex + 1);
                        taskPanel.revalidate();
                        taskPanel.repaint();
                        saveTasks();
                    }
                }
            });

            panel.add(new JLabel("Enter Subtask:"), BorderLayout.NORTH);
            panel.add(scrollPane, BorderLayout.CENTER);

            JDialog dialog = new JDialog(frame, "New Subtask", true);
            dialog.getContentPane().add(panel);
            dialog.pack();
            dialog.setLocationRelativeTo(frame);
            dialog.setVisible(true);
        }


    }
}



