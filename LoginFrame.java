import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.awt.event.*;

public class LoginFrame extends JFrame {

    private UserManager um;
    private ReservationManager rm;
    private FileManager fm;

    private JTextField idField;
    private JPasswordField passwordField;

    public LoginFrame(UserManager um,
                      ReservationManager rm,
                      FileManager fm) {

        this.um = um;
        this.rm = rm;
        this.fm = fm; //기존 파일에서 불러온 Manager 객체를 받는다.

        setTitle("동아리 합주실 예약 시스템");
        setSize(400, 320);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel panel = new JPanel(new BorderLayout(10, 20));

        panel.setBorder(
                BorderFactory.createEmptyBorder(25, 30, 25, 30));

        // 상단 제목
        JLabel title = new JLabel(
                "BAND ROOM", SwingConstants.CENTER);

        title.setFont(new Font(
                "SansSerif", Font.BOLD, 28));

        panel.add(title, BorderLayout.NORTH);


        // 학번과 비밀번호 입력 영역
        JPanel inputPanel = new JPanel(
                new GridLayout(2, 2, 10, 10));

        idField = new JTextField();
        passwordField = new JPasswordField();

        inputPanel.add(new JLabel("학번"));
        inputPanel.add(idField);

        inputPanel.add(new JLabel("비밀번호"));
        inputPanel.add(passwordField);

        panel.add(inputPanel, BorderLayout.CENTER);


        // 버튼 영역
        JPanel buttonPanel = new JPanel(
                new GridLayout(2, 1, 5, 5));

        JButton loginButton = new JButton("로그인");
        JButton registerButton = new JButton("회원가입");

        loginButton.setBackground(new Color(49, 95, 78));
        loginButton.setForeground(Color.WHITE);

        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);

        panel.add(buttonPanel, BorderLayout.SOUTH);


        // 버튼 이벤트 등록
        loginButton.addActionListener(e -> login());

        registerButton.addActionListener(e -> register());

        passwordField.addActionListener(e -> login());

        setContentPane(panel);
        setVisible(true);
        
    }


    // 로그인 처리
    private void login() {

        String studentId = idField.getText().trim();

        String password =
                new String(passwordField.getPassword());

        User user = um.login(studentId, password);

        if (user == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "학번 또는 비밀번호가 올바르지 않습니다.");

            return;
        }

        dispose();

        new CalendarFrame(user, um, rm, fm);
        // 이후 예약 화면과 연결할 위치
    }


    // 회원가입 처리
    private void register() {

        JTextField id = new JTextField();
        JTextField name = new JTextField();

        JPasswordField password = new JPasswordField();
        JPasswordField confirm = new JPasswordField();

        JPanel panel = new JPanel(
                new GridLayout(4, 2, 10, 10));

        panel.add(new JLabel("학번"));
        panel.add(id);

        panel.add(new JLabel("이름"));
        panel.add(name);

        panel.add(new JLabel("비밀번호"));
        panel.add(password);

        panel.add(new JLabel("비밀번호 확인"));
        panel.add(confirm);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "회원가입",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION)
            return;

        String studentId = id.getText().trim();
        String userName = name.getText().trim();

        String pw = new String(password.getPassword());
        String pwConfirm = new String(confirm.getPassword());

        // 학번 형식 검사
        if (!studentId.matches("[0-9]{8}")) {

            JOptionPane.showMessageDialog(
                    this, "학번은 숫자 8자리여야 합니다.");

            return;
        }

        // 중복 학번 검사
        if (um.findUser(studentId) != null) {

            JOptionPane.showMessageDialog(
                    this, "이미 가입된 학번입니다.");

            return;
        }

        // 이름 검사
        if (userName.isBlank()) {

            JOptionPane.showMessageDialog(
                    this, "이름을 입력해주세요.");

            return;
        }

        // 비밀번호 형식 검사
        if (!pw.matches("[!-~]{8,}")) {

            JOptionPane.showMessageDialog(
                    this,
                    "비밀번호는 영문, 숫자, 특수문자로"
                    + " 8자 이상 입력해주세요.");

            return;
        }

        // 비밀번호 일치 검사
        if (!pw.equals(pwConfirm)) {

            JOptionPane.showMessageDialog(
                    this, "비밀번호가 일치하지 않습니다.");

            return;
        }

        // 실제 회원가입
        if (um.register(studentId, userName, pw)) {

            try {

                fm.saveUsers(um);

            } catch (IOException | RuntimeException e) {

                // 저장 실패한 회원가입 취소
                um.rollbackRegistration(studentId);

                JOptionPane.showMessageDialog(
                        this,
                        "회원 정보 저장에 실패했습니다.\n"
                        + "회원가입을 취소했습니다.\n"
                        + e.getMessage());

                return;
            }

            JOptionPane.showMessageDialog(
                    this, "회원가입이 완료되었습니다.");

            idField.setText(studentId);

        } else {

            JOptionPane.showMessageDialog(
                    this, "회원가입에 실패했습니다.");
        }
    }
    
    
}