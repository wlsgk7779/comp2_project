import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class LoginScreen extends JFrame {
    private JTextField idField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private Map<String, String> map = new HashMap<>();
    private String id;

    public LoginScreen() throws FileNotFoundException {
        setTitle("게임 로그인");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        File file = new File("src/User_Information.txt");
        BufferedReader bufferedReader = new BufferedReader(new FileReader(file));


        try {
            while((id = bufferedReader.readLine()) != null){
                String[] parts = id.split(" ");
                String key = parts[0];
                String value =parts[1];
                map.put(key, value);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }



        JPanel panel = new JPanel(){
            private Image backgroundImage = new ImageIcon(getClass().getResource("/background.png")).getImage();

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
            }
        };
        panel.setLayout(null);

        // 아이디 입력 필드
        idField = new JTextField();
        idField.setFont(new Font("맑은 고딕", Font.PLAIN, 18));
        idField.setBounds(235, 290, 235, 30);
        idField.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(idField);

        //비밀번호 입력 필드
        passwordField = new JPasswordField();
        passwordField.setFont(new Font("맑은 고딕", Font.PLAIN, 18));
        passwordField.setBounds(235,355,235,30);
        passwordField.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(passwordField);

        // 하단 패널: 로그인 버튼
        loginButton = new JButton("로그인");
        ImageIcon normalIcon = new ImageIcon(getClass().getResource("/button_normal.png"));
        loginButton.setIcon(normalIcon);
        loginButton.setBorderPainted(false);
        loginButton.setContentAreaFilled(false);
        loginButton.setFocusPainted(false);
        loginButton.addActionListener(new LoginActionListener());
        loginButton.setBounds(200, 430, 200, 50);
        panel.add(loginButton);

        add(panel);
        setSize(600, 600);
        setLocationRelativeTo(null); // 화면 중앙에 표시
        setResizable(false);
        setVisible(true);
    }

    private class LoginActionListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String id = idField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();

            if (id.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(LoginScreen.this, "ID와 비밀번호를 입력하세요!", "오류", JOptionPane.ERROR_MESSAGE);
            } else {
                if(map.containsKey(id) && password.equals(map.get(id))){
                    JOptionPane.showMessageDialog(LoginScreen.this, "환영합니다, " + id + "님!");
                    new Card_Add(id); // Card_Add 게임 화면 열기
                    dispose(); // 로그인 화면 닫기
                }
                else{
                    JOptionPane.showMessageDialog(LoginScreen.this, "ID와 비밀번호가 틀렸습니다!", "오류", JOptionPane.ERROR_MESSAGE);

                }

            }
        }
    }

    public static void main(String[] args) throws FileNotFoundException {
        new LoginScreen();
    }
}
