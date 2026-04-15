import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.TimerTask;
import java.util.Timer;

public class Card_Add extends JFrame {
    private static final int GRID_SIZE = 4;
    private JButton[][] cardButtons;
    private boolean[][] revealed;
    private int[][] cardValues;
    private JLabel statusLabel;
    private Net_client client;
    private ImageIcon cardBackImage;
    private ImageIcon[] cardFrontImages;
    private boolean isMyTurn = false; // 현재 클라이언트의 턴 여부
    private String UserName;
    private int score = 0;
    private int cardValue = 0;
    JTextArea messageArea;

    public Card_Add(String Nic_name) {
        UserName = Nic_name;

        setTitle("카드 매칭 게임");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        client = new Net_client(this);
        client.Connect_Server();
        client.sendClientNicname(Nic_name);
        loadCardImages();

        JPanel topPanel = new JPanel();
        statusLabel = new JLabel("게임 시작! 첫 번째 카드를 선택하세요.");
        statusLabel.setFont(new Font("맑은고딕", Font.BOLD, 16));
        topPanel.add(statusLabel);
        topPanel.setBackground(Color.LIGHT_GRAY);
        add(topPanel, BorderLayout.NORTH);

        JPanel gamePanel = new JPanel();
        gamePanel.setLayout(new GridLayout(GRID_SIZE, GRID_SIZE));
        gamePanel.setBackground(Color.BLACK);
        cardButtons = new JButton[GRID_SIZE][GRID_SIZE];
        revealed = new boolean[GRID_SIZE][GRID_SIZE];

        for (int row = 0; row < GRID_SIZE; row++) {
            for (int col = 0; col < GRID_SIZE; col++) {
                JButton button = new JButton();
                button.setIcon(cardBackImage);
                button.setPreferredSize(new Dimension(100, 150));
                button.setContentAreaFilled(false);
                button.setBorderPainted(false);
                button.addActionListener(new CardClickListener(row, col));
                cardButtons[row][col] = button;
                gamePanel.add(button);
            }
        }
        add(gamePanel, BorderLayout.CENTER);
        setSize(600, 800);
        setVisible(true);

        JPanel bottomPanel = new JPanel(); //하단 패널 구성
        bottomPanel.setLayout(new BorderLayout());
        messageArea = new JTextArea();
        messageArea.setEditable(false);
        messageArea.setFont(new Font("맑은고딕", Font.PLAIN, 14));
        messageArea.setLineWrap(true); //글자가 영역 초과시 줄바꿈
        messageArea.setWrapStyleWord(true);

        JScrollPane scrollPane = new JScrollPane(messageArea); //스크롤 추가
        scrollPane.setPreferredSize(new Dimension(600, 100)); // 크기 설정
        bottomPanel.add(scrollPane, BorderLayout.CENTER);

        bottomPanel.setBackground(Color.LIGHT_GRAY);
        add(bottomPanel, BorderLayout.SOUTH);


    }
    public void appendMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            messageArea.append(message + "\n");
            messageArea.setCaretPosition(messageArea.getDocument().getLength());
        });
    }

    private void loadCardImages() {
        cardBackImage = new ImageIcon(getClass().getResource("/Cardimage/Card9.png"));
        cardFrontImages = new ImageIcon[(GRID_SIZE * GRID_SIZE) / 2];
        for (int i = 0; i < cardFrontImages.length; i++) {
            cardFrontImages[i] = new ImageIcon(getClass().getResource("/Cardimage/Card" + (i + 1) + ".png"));

        }
    }

    public void initializeBoard(int[][] serverCardValues) {
        this.cardValues = serverCardValues;
    }

    public void updateScore(int newScore) {
        score += newScore;///////////////
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("현재 점수: " + score + (isMyTurn ? " | 당신의 턴입니다!" : " | 상대방의 턴입니다."));
        });
    }

    public void updateCard(int row, int col) {
        SwingUtilities.invokeLater(() -> {
            revealed[row][col] = true;
            cardValue = cardValues[row][col];
            cardButtons[row][col].setIcon(cardFrontImages[cardValue - 1]);
        });
    }

    public void updateMatch(int row1, int col1, int row2, int col2, boolean isMatched) {

        SwingUtilities.invokeLater(() -> {
            if (isMatched) {
                cardButtons[row1][col1].setEnabled(false);
                cardButtons[row2][col2].setEnabled(false);
                boolean allMatched = true;
                for (int i = 0; i < GRID_SIZE; i++) {
                    for (int j = 0; j < GRID_SIZE; j++) {
                        if (!revealed[i][j]) {
                            allMatched = false;
                            break;
                        }
                    }
                    if (!allMatched) break;
                }

                if (allMatched) {
                    showMessage("축하합니다! 게임이 종료되었습니다. 최종 점수: " + score);
                }

            } else {
                cardButtons[row1][col1].setIcon(cardFrontImages[cardValues[row1][col1] - 1]);
                cardButtons[row2][col2].setIcon(cardFrontImages[cardValues[row2][col2] - 1]);
                Timer timer = new Timer();
                TimerTask task = new TimerTask() {
                    public void run() {
                        cardButtons[row1][col1].setIcon(cardBackImage);
                        cardButtons[row2][col2].setIcon(cardBackImage);
                        revealed[row1][col1] = false;
                        revealed[row2][col2] = false;
                    }
                };


                timer.schedule(task, 500);
            }
        });
    }
    // Card_Add 클래스 내부에 추가
    public void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message);
    }


    public void setTurn(boolean isMyTurn) {
        this.isMyTurn = isMyTurn;
        SwingUtilities.invokeLater(() -> {
            if (isMyTurn) {
                statusLabel.setText("당신의 턴입니다! 카드를 선택하세요."+"당신의 점수:"+score);
            } else {
                statusLabel.setText("상대방의 턴입니다. 기다려주세요."+"당신의 점수:"+score);
            }
        });
    }

    private class CardClickListener implements ActionListener {
        private int row, col;

        public CardClickListener(int row, int col) {
            this.row = row;
            this.col = col;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            if (revealed[row][col]) return;
            setTurn(isMyTurn);

            if (!isMyTurn) {
                JOptionPane.showMessageDialog(Card_Add.this, "현재 당신의 턴이 아닙니다!");
                return;
            }

            client.sendCardSelection(row, col);
        }
    }

    public static void main(String[] args) {

    }
}
