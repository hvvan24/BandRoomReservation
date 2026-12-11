import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DateTimeException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import javax.swing.table.DefaultTableModel;

public class CalendarFrame extends JFrame {

    private User user;
    private UserManager um;
    private ReservationManager rm;
    private FileManager fm;

    private LocalDate weekStart;
    
    private Timer refreshTimer;
    private LocalDateTime lastRefreshTime;
    
    private JLabel weekLabel;
    private JLabel countLabel;
    private JButton dateButton;
    private LocalDate selectedDate;
    private JPanel calendarPanel;
    
    private JPanel dateHeaderPanel;

    private static final int ROW_HEIGHT = 40;

    private static final Color GRID_COLOR =
            new Color(215, 215, 215);

    private static final Color TODAY_COLOR =
            new Color(98, 65, 165);

    private static final int OPEN_TIME = 480;
    private static final int CLOSE_TIME = 1440;
    private static final int TIME_UNIT = 30;

    private static final Color MY_COLOR =
            new Color(185, 204, 229);

    private static final Color OTHER_COLOR =
            new Color(183, 212, 191);

    private static final Color PAST_COLOR =
            new Color(220, 220, 220);


    // 생성자
    public CalendarFrame(User user,
                         UserManager um,
                         ReservationManager rm,
                         FileManager fm) {

        this.user = user;
        this.um = um;
        this.rm = rm;
        this.fm = fm;

        weekStart = rm.getWeekStart(LocalDate.now());
        selectedDate = LocalDate.now();

        setTitle("동아리 합주실 예약 시스템");
        setSize(1100, 850);
        setMinimumSize(new Dimension(800, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(
                new BorderLayout(10, 10));

        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(
                        15, 15, 15, 15));


        // 상단 영역
        JPanel topPanel = new JPanel(
                new BorderLayout(5, 10));

        JPanel header = new JPanel(
                new BorderLayout());

        JLabel title = new JLabel("BAND ROOM");

        title.setFont(new Font(
                "SansSerif", Font.BOLD, 28));

        header.add(title, BorderLayout.WEST);


        // 회원 정보 및 로그아웃 버튼
        JPanel userPanel = new JPanel();

        userPanel.add(new JLabel(
                user.getName() + "님"));

        JButton myReservationButton = new JButton("내 예약");

        JButton logoutButton = new JButton("로그아웃");

        userPanel.add(myReservationButton);
        userPanel.add(logoutButton);

        // 내 예약 버튼 이벤트
        myReservationButton.addActionListener(e -> {

            showMyReservations();
        });
        
        header.add(userPanel, BorderLayout.EAST);

        topPanel.add(header, BorderLayout.NORTH);


        // 주간 이동 버튼
        JPanel navigation = new JPanel(
                new FlowLayout(FlowLayout.CENTER));

        JButton prevButton = new JButton("<");
        JButton nextButton = new JButton(">");
        JButton todayButton = new JButton("이번 주");

        weekLabel = new JLabel();

        weekLabel.setFont(new Font(
                "SansSerif", Font.BOLD, 20));

        navigation.add(prevButton);
        navigation.add(weekLabel);
        navigation.add(nextButton);
        navigation.add(todayButton);
     	// 날짜 이동 버튼
        dateButton = new JButton();

        navigation.add(new JLabel("날짜 이동"));
        navigation.add(dateButton);

        // 날짜 버튼을 누르면 달력 표시
        dateButton.addActionListener(e -> showDatePicker());

        topPanel.add(navigation, BorderLayout.CENTER);


        // 주간 예약 횟수
        countLabel = new JLabel();

        topPanel.add(countLabel, BorderLayout.SOUTH);

        mainPanel.add(topPanel, BorderLayout.NORTH);


        // 시간표 영역
        calendarPanel = new JPanel();
        calendarPanel.setBackground(GRID_COLOR);

        dateHeaderPanel = new JPanel();
        dateHeaderPanel.setBackground(GRID_COLOR);

        JScrollPane scrollPane =
                new JScrollPane(calendarPanel);

        // 요일과 날짜 헤더를 상단에 고정
        scrollPane.setColumnHeaderView(dateHeaderPanel);

        scrollPane.getVerticalScrollBar()
                .setUnitIncrement(ROW_HEIGHT);

        scrollPane.setBorder(
                BorderFactory.createEmptyBorder());

        mainPanel.add(scrollPane, BorderLayout.CENTER);


        // 하단 안내
        JLabel guide = new JLabel(
                "흰색: 예약 가능  |  파란색: 내 예약"
                + "  |  초록색: 다른 회원 예약"
                + "  |  회색: 예약 불가");

        mainPanel.add(guide, BorderLayout.SOUTH);


        // 이전 주 이동
        prevButton.addActionListener(e -> {

            weekStart = weekStart.minusWeeks(1);

            refreshCalendar();
        });


        // 다음 주 이동
        nextButton.addActionListener(e -> {

            LocalDate lastWeek =
                    rm.getWeekStart(LocalDate.now())
                      .plusWeeks(2);

            if (weekStart.isBefore(lastWeek)) {

                weekStart = weekStart.plusWeeks(1);

                refreshCalendar();

            } else {

                showMessage(
                        "다다음 주까지만 예약할 수 있습니다.");
            }
        });


        // 이번 주 이동
        todayButton.addActionListener(e -> {

            selectedDate = LocalDate.now();

            weekStart = rm.getWeekStart(selectedDate);

            refreshCalendar();
        });


        // 로그아웃
        logoutButton.addActionListener(e -> {

            refreshTimer.stop();

            dispose();

            new LoginFrame(um, rm, fm);
        });


        setContentPane(mainPanel);

        refreshCalendar();

        startAutoRefresh();

        setVisible(true);
    }


    // 1. 시간을 문자열로 변환
    private String formatTime(int time) {

        return String.format(
                "%02d:%02d", time / 60, time % 60);
    }


    // 2. 주간 시간표 갱신
    private void refreshCalendar() {

        // 선택 날짜 갱신
        if (selectedDate.isBefore(weekStart)
                || selectedDate.isAfter(weekStart.plusDays(6))) {

            selectedDate = weekStart;
        }

        dateButton.setText(selectedDate.toString() + "  ▾");


        // 기존 시간표 및 날짜 헤더 제거
        calendarPanel.removeAll();
        dateHeaderPanel.removeAll();


        // 시간표 배치 설정
        calendarPanel.setLayout(
                createCalendarLayout(32, ROW_HEIGHT));

        calendarPanel.setPreferredSize(
                new Dimension(960, 32 * ROW_HEIGHT));


        // 날짜 헤더 배치 설정
        dateHeaderPanel.setLayout(
                createCalendarLayout(1, 65));

        dateHeaderPanel.setPreferredSize(
                new Dimension(960, 65));


        // 상단 주간 날짜 표시
        LocalDate sunday = weekStart.plusDays(6);

        weekLabel.setText(
                weekStart.getMonthValue() + "월 "
                + weekStart.getDayOfMonth() + "일 ~ "
                + sunday.getMonthValue() + "월 "
                + sunday.getDayOfMonth() + "일");


        // 주간 예약 횟수 표시
        int count = rm.getWeeklyCount(
                user.getStudentId(), weekStart);

        countLabel.setText(
                "표시 중인 주의 예약 횟수: "
                + count + " / 3회"
                + "    남은 예약: "
                + (3 - count) + "회");


        // 요일 및 날짜 헤더
        String[] days = {
                "월", "화", "수", "목",
                "금", "토", "일"
        };

        JLabel timeHeader = new JLabel(
                "시간", SwingConstants.CENTER);

        timeHeader.setOpaque(true);
        timeHeader.setBackground(Color.WHITE);

        addCalendarCell(
                dateHeaderPanel, timeHeader, 0, 0, 1);


        for (int day = 0; day < 7; day++) {

            LocalDate date = weekStart.plusDays(day);

            JLabel label = new JLabel(
                    "<html><center>"
                    + days[day] + "<br>"
                    + "<font size='5'><b>"
                    + date.getDayOfMonth()
                    + "</b></font>"
                    + "</center></html>",
                    SwingConstants.CENTER);

            label.setOpaque(true);
            label.setBackground(Color.WHITE);

            // 오늘 날짜 강조
            if (date.equals(LocalDate.now())) {

                label.setForeground(TODAY_COLOR);
            }

            addCalendarCell(
                    dateHeaderPanel, label, day + 1, 0, 1);
        }


        // 왼쪽 시간 표시
        for (int time = OPEN_TIME;
             time < CLOSE_TIME;
             time += TIME_UNIT) {

            int row = (time - OPEN_TIME) / TIME_UNIT;

            JLabel label = new JLabel(
                    formatTime(time),
                    SwingConstants.CENTER);

            label.setOpaque(true);
            label.setBackground(new Color(245, 245, 245));

            label.setFont(new Font(
                    "SansSerif", Font.PLAIN, 12));

            addCalendarCell(
                    calendarPanel, label, 0, row, 1);
        }


        // 월요일부터 일요일까지 각각 생성
        for (int day = 0; day < 7; day++) {

            LocalDate date = weekStart.plusDays(day);

            int time = OPEN_TIME;

            while (time < CLOSE_TIME) {

                int selectedTime = time;

                int row =
                        (time - OPEN_TIME) / TIME_UNIT;


                // 해당 시간에 존재하는 예약 검색
                Reservation r = rm.findReservation(
                        date, selectedTime);


                // 예약 버튼 생성
                JButton button = new JButton();

                button.setFocusPainted(false);
                button.setContentAreaFilled(false);
                button.setOpaque(true);

                button.setMargin(
                        new Insets(2, 2, 2, 2));

                button.setBorder(
                        BorderFactory.createEmptyBorder());

                button.setFont(new Font(
                        "SansSerif", Font.PLAIN, 12));


                // 이미 예약되어 있는 시간
                if (r != null) {

                    User owner =
                            um.findUser(r.getUserId());

                    String ownerName = owner == null
                            ? r.getUserId()
                            : owner.getName();


                    // 예약이 차지하는 칸의 개수
                    int span = (r.getEndTime()
                            - r.getStartTime()) / TIME_UNIT;


                    // 예약자, 제목, 이용 시간
                    String timeText =
                            formatTime(r.getStartTime())
                            + " ~ "
                            + formatTime(r.getEndTime());


                    if (span == 1) {

                        button.setText(
                                "<html><center>"
                                + escapeHtml(ownerName)
                                + "</center></html>");

                    } else if (span == 2) {

                        button.setText(
                                "<html><center><b>"
                                + escapeHtml(ownerName)
                                + "</b><br>"
                                + timeText
                                + "</center></html>");

                    } else {

                        button.setText(
                                "<html><center><b>"
                                + escapeHtml(ownerName)
                                + "</b><br>"
                                + escapeHtml(r.getTitle())
                                + "<br>"
                                + timeText
                                + "</center></html>");
                    }


                    // 마우스를 올리면 상세정보 표시
                    button.setToolTipText(
                            escapeHtml(ownerName)
                            + " / "
                            + escapeHtml(r.getTitle())
                            + " / "
                            + timeText);


                    // 본인 예약과 다른 회원 예약 구분
                    // 예약 종료 시간이 지났는지 검사
                    boolean finished = !r.getDate()
                            .atStartOfDay()
                            .plusMinutes(r.getEndTime())
                            .isAfter(LocalDateTime.now());

                    if (finished) {

                        // 이용 완료된 예약
                        button.setBackground(new Color(169, 169, 169));

                    } 
                    
                    else if (r.getUserId().equals(
                            user.getStudentId())) {

                        button.setBackground(MY_COLOR);

                    } 
                    
                    else {

                        button.setBackground(OTHER_COLOR);
                    }


                    // 예약 상세정보 이벤트
                    button.addActionListener(
                            e -> showReservation(r));


                    // 여러 칸을 차지하는 버튼 추가
                    addCalendarCell(
                            calendarPanel,
                            button,
                            day + 1,
                            row,
                            span);


                    // 예약 종료 시간으로 바로 이동
                    time = r.getEndTime();

                } else {

                    // 예약되지 않은 시간
                    button.setBackground(Color.WHITE);

                    if (!rm.isValidDate(date)
                            || !date.atStartOfDay()
                                .plusMinutes(selectedTime)
                                .isAfter(LocalDateTime.now())) {

                        button.setBackground(PAST_COLOR);
                        button.setEnabled(false);
                    }


                    button.addActionListener(
                            e -> handleSlotClick(
                                    date, selectedTime));


                    addCalendarCell(
                            calendarPanel,
                            button,
                            day + 1,
                            row,
                            1);


                    // 다음 30분으로 이동
                    time += TIME_UNIT;
                }
            }
        }


        dateHeaderPanel.revalidate();
        dateHeaderPanel.repaint();

        calendarPanel.revalidate();
        calendarPanel.repaint();
    }


    // 3. 시간표 클릭 처리
    private void handleSlotClick(LocalDate date, int time) {

        Reservation r = rm.findReservation(date, time);

        if (r == null) {

            createReservation(date, time);

        } else {

            showReservation(r);
        }
    }


    // 4. 이용 시간 선택 콤보박스 생성
    private JComboBox<String> createDurationBox() {

        String[] durations = {
                "30분", "1시간",
                "1시간 30분", "2시간"
        };

        return new JComboBox<>(durations);
    }


    // 5. 신규 예약 신청
    private void createReservation(
            LocalDate date, int startTime) {

        JTextField titleField =
                new JTextField("개인 연습");

        JComboBox<String> durationBox =
                createDurationBox();

        JPanel panel = new JPanel(
                new GridLayout(4, 2, 10, 10));

        panel.add(new JLabel("예약 날짜"));
        panel.add(new JLabel(date.toString()));

        panel.add(new JLabel("시작 시간"));
        panel.add(new JLabel(formatTime(startTime)));

        panel.add(new JLabel("예약 이름"));
        panel.add(titleField);

        panel.add(new JLabel("이용 시간"));
        panel.add(durationBox);


        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "개인 연습 예약",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION)
            return;


        String title = titleField.getText().trim();

        int duration =
                (durationBox.getSelectedIndex() + 1) * 30;

        int endTime = startTime + duration;


        Reservation r = new Reservation(
                user.getStudentId(),
                title,
                date,
                startTime,
                endTime);


     // 예약 등록 전 기존 목록 백업
        ArrayList<Reservation> backup = rm.createSnapshot();

        if (rm.addReservation(r)) {

            saveAndRefresh("예약이 완료되었습니다.", backup);
        }
        
        else {

            String error = rm.getAddReservationError(r);

            showMessage(error == null
                    ? "예약에 실패했습니다."
                    : error);
        }
    }


    // 6. 예약 상세정보
    private void showReservation(Reservation r) {

        User owner = um.findUser(r.getUserId());

        String ownerName = owner == null
                ? r.getUserId()
                : owner.getName();


        String message =
                "예약자: " + ownerName + "\n"
                + "예약 이름: " + r.getTitle() + "\n"
                + "날짜: " + r.getDate() + "\n"
                + "시간: "
                + formatTime(r.getStartTime())
                + " ~ "
                + formatTime(r.getEndTime());


        // 본인 예약 여부 검사
        boolean isMine = r.getUserId().equals(
                user.getStudentId());

        // 예약 시작 여부 검사
        boolean started = !r.getDate().atStartOfDay()
                .plusMinutes(r.getStartTime())
                .isAfter(LocalDateTime.now());


        // 다른 사람의 예약 또는 지난 예약은 조회만 가능
        if (!isMine || started) {

            JOptionPane.showMessageDialog(
                    this,
                    message,
                    "예약 상세정보",
                    JOptionPane.INFORMATION_MESSAGE);

            return;
        }


        String[] options = {
                "이름 변경",
                "시간 변경",
                "예약 취소",
                "닫기"
        };


        int choice = JOptionPane.showOptionDialog(
                this,
                message,
                "예약 상세정보",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[3]);


        switch (choice) {

            case 0:
                changeTitle(r);
                break;

            case 1:
                changeTime(r);
                break;

            case 2:
                cancelReservation(r);
                break;

            default:
                break;
        }
    }


    // 7. 예약 이름 변경
    private void changeTitle(Reservation r) {

        String newTitle = JOptionPane.showInputDialog(
                this,
                "새로운 예약 이름을 입력하세요.",
                r.getTitle());

        if (newTitle == null)
            return;
        
        if (newTitle.isBlank()) {

            showMessage("예약 제목을 입력해주세요.");

            return;
        }


     // 제목 변경 전 기존 목록 백업
        ArrayList<Reservation> backup = rm.createSnapshot();

        if (rm.updateTitle(
                user.getStudentId(),
                r.getDate(),
                r.getStartTime(),
                newTitle.trim())) {

            saveAndRefresh(
                    "예약 이름이 변경되었습니다.", backup);
        } 
        
        else {

            showMessage("예약 이름 변경에 실패했습니다.");
        }
    }


    // 8. 예약 날짜 및 시간 변경
    private void changeTime(Reservation r) {

        JTextField dateField = new JTextField(
                r.getDate().toString());


        // 가능한 시작 시간을 콤보박스에 추가
        JComboBox<String> startBox = new JComboBox<>();

        for (int time = OPEN_TIME;
             time < CLOSE_TIME;
             time += TIME_UNIT) {

            startBox.addItem(formatTime(time));
        }


        // 기존 시작 시간 선택
        startBox.setSelectedIndex(
                (r.getStartTime() - OPEN_TIME) / 30);


        // 기존 이용 시간 선택
        JComboBox<String> durationBox =
                createDurationBox();

        durationBox.setSelectedIndex(
                (r.getEndTime() - r.getStartTime())
                / 30 - 1);


        JPanel panel = new JPanel(
                new GridLayout(3, 2, 10, 10));

        panel.add(new JLabel("날짜 (YYYY-MM-DD)"));
        panel.add(dateField);

        panel.add(new JLabel("시작 시간"));
        panel.add(startBox);

        panel.add(new JLabel("이용 시간"));
        panel.add(durationBox);


        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "예약 시간 변경",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION)
            return;


        try {

            LocalDate newDate = LocalDate.parse(
                    dateField.getText().trim());

            int newStartTime = OPEN_TIME
                    + startBox.getSelectedIndex() * 30;

            int duration =
                    (durationBox.getSelectedIndex() + 1) * 30;

            int newEndTime = newStartTime + duration;


         // 시간 변경 전 기존 목록 백업
            ArrayList<Reservation> backup = rm.createSnapshot();

            if (rm.updateTime(
                    user.getStudentId(),
                    r.getDate(),
                    r.getStartTime(),
                    newDate,
                    newStartTime,
                    newEndTime)) {

                if (saveAndRefresh(
                        "예약 날짜 및 시간이 변경되었습니다.",
                        backup)) {

                    selectedDate = newDate;

                    weekStart = rm.getWeekStart(newDate);

                    refreshCalendar();
                }

            }
            
            else {

                String error = rm.getUpdateTimeError(
                        user.getStudentId(),
                        r.getDate(),
                        r.getStartTime(),
                        newDate,
                        newStartTime,
                        newEndTime);

                showMessage(error == null
                        ? "예약 변경에 실패했습니다."
                        : error);
            }

        } catch (DateTimeException e) {

            showMessage(
                    "날짜를 YYYY-MM-DD 형식으로 입력하세요.");
        }
    }


    // 9. 예약 취소
 
    private void cancelReservation(Reservation r) {

        int result = JOptionPane.showConfirmDialog(
                this,
                "해당 예약을 취소하시겠습니까?",
                "예약 취소",
                JOptionPane.YES_NO_OPTION);

        if (result != JOptionPane.YES_OPTION)
            return;

        // 예약 취소 전 기존 목록 백업
        ArrayList<Reservation> backup = rm.createSnapshot();

        if (rm.cancelReservation(
                user.getStudentId(),
                r.getDate(),
                r.getStartTime())) {

            saveAndRefresh("예약이 취소되었습니다.", backup);

        } else {

            showMessage("예약 취소에 실패했습니다.");
        }
    }


    // 10. 파일 저장 및 시간표 갱신
    private boolean saveAndRefresh(
            String message,
            ArrayList<Reservation> backup) {

        try {

            fm.saveReservations(rm);

        } catch (IOException | RuntimeException e) {

            // 저장 실패 시 변경 이전 상태로 복구
            rm.restoreSnapshot(backup);

            refreshCalendar();

            showMessage(
                    "파일 저장에 실패했습니다.\n"
                    + "변경 사항을 취소하고 기존 상태로 복구했습니다.\n"
                    + e.getMessage());

            return false;
        }

        refreshCalendar();

        showMessage(message);

        return true;
    }


    // 11. 메시지 출력
    private void showMessage(String message) {

        JOptionPane.showMessageDialog(this, message);
    }
    
 // 날짜 선택 달력 팝업
    private void showDatePicker() {

        JPopupMenu popup = new JPopupMenu();

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        popup.add(panel);

        buildDatePicker(
                popup,
                panel,
                selectedDate.withDayOfMonth(1));

        popup.show(dateButton, 0, dateButton.getHeight());
    }


    // 달력의 월별 화면 생성
    private void buildDatePicker(JPopupMenu popup,
                                 JPanel panel,
                                 LocalDate month) {

        panel.removeAll();

        panel.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10));


        // 달력 상단
        JPanel header = new JPanel(new BorderLayout());

        JButton prev = new JButton("<");
        JButton next = new JButton(">");

        JLabel monthLabel = new JLabel(
                month.getYear() + "년 "
                + month.getMonthValue() + "월",
                SwingConstants.CENTER);

        header.add(prev, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(next, BorderLayout.EAST);

        panel.add(header, BorderLayout.NORTH);


        // 달력 날짜 영역
        JPanel daysPanel = new JPanel(
                new GridLayout(0, 7, 3, 3));

        String[] days = {
                "월", "화", "수", "목", "금", "토", "일"
        };

        for (String day : days) {

            daysPanel.add(
                    new JLabel(day, SwingConstants.CENTER));
        }


        // 해당 월의 시작 요일
        int offset = month.getDayOfWeek().getValue() - 1;


        // 1일 이전의 빈 공간 생성
        for (int i = 0; i < offset; i++) {

            daysPanel.add(new JLabel(""));
        }


        // 해당 월의 날짜 버튼 생성
        for (int i = 1; i <= month.lengthOfMonth(); i++) {

            LocalDate date = month.withDayOfMonth(i);

            JButton dayButton =
                    new JButton(String.valueOf(i));

            dayButton.setPreferredSize(
                    new Dimension(42, 35));

            dayButton.setMargin(new Insets(2, 2, 2, 2));


            // 오늘 날짜 강조
            if (date.equals(LocalDate.now())) {

                dayButton.setBackground(
                        new Color(98, 65, 165));

                dayButton.setForeground(Color.WHITE);
            }


            // 다다음 주 일요일 이후 날짜 선택 제한
            LocalDate lastDate =
                    rm.getWeekStart(LocalDate.now())
                      .plusWeeks(2).plusDays(6);

            if (date.isAfter(lastDate)) {

                dayButton.setEnabled(false);
            }


            // 날짜 선택 이벤트
            dayButton.addActionListener(e -> {

                selectedDate = date;

                weekStart = rm.getWeekStart(date);

                popup.setVisible(false);

                refreshCalendar();
            });

            daysPanel.add(dayButton);
        }

        panel.add(daysPanel, BorderLayout.CENTER);


        // 이전 달 이동
        prev.addActionListener(e -> {

            buildDatePicker(
                    popup, panel, month.minusMonths(1));
        });


        // 다음 달 이동
        next.addActionListener(e -> {

            buildDatePicker(
                    popup, panel, month.plusMonths(1));
        });

        panel.revalidate();
        panel.repaint();

        popup.pack();
    }
    
    private GridBagLayout createCalendarLayout(
            int rows, int rowHeight) {

        GridBagLayout layout = new GridBagLayout();

        layout.columnWidths = new int[8];
        layout.columnWeights = new double[8];

        layout.rowHeights = new int[rows];


        // 첫 번째 열은 시간 표시
        layout.columnWidths[0] = 70;

        // 나머지 일곱 열은 요일
        for (int i = 1; i < 8; i++) {

            layout.columnWidths[i] = 127;
        }


        // 창 크기에 따라 열의 너비 조절
        for (int i = 0; i < 8; i++) {

            layout.columnWeights[i] = 1.0;
        }


        // 모든 행의 기본 높이 설정
        for (int i = 0; i < rows; i++) {

            layout.rowHeights[i] = rowHeight;
        }

        return layout;
    }
    
    private void addCalendarCell(
            JPanel panel,
            Component component,
            int col,
            int row,
            int span) {

        GridBagConstraints gbc =
                new GridBagConstraints();

        gbc.gridx = col;
        gbc.gridy = row;

        gbc.gridwidth = 1;
        gbc.gridheight = span;

        gbc.fill = GridBagConstraints.BOTH;

        gbc.insets = new Insets(0, 0, 1, 1);

        component.setMinimumSize(
                new Dimension(1, 1));

        component.setPreferredSize(
                new Dimension(1, 1));

        panel.add(component, gbc);
    }
    
    private String escapeHtml(String text) {

        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;");
    }
    
    private void startAutoRefresh() {

        lastRefreshTime = LocalDateTime.now()
                .withSecond(0).withNano(0);

        refreshTimer = new Timer(1000, e -> {

            LocalDateTime now = LocalDateTime.now()
                    .withSecond(0).withNano(0);

            // 분 단위로 시간이 변경되었는지 확인
            if (!now.equals(lastRefreshTime)) {

                lastRefreshTime = now;

                refreshCalendar();
            }
        });

        refreshTimer.start();
    }
    
    // 내 예약 목록 조회 및 관리
    private void showMyReservations() {

        while (true) {

            // 본인의 예약을 저장할 ArrayList
            ArrayList<Reservation> myReservations =
                    new ArrayList<>();


            // 전체 예약 중 본인의 예약만 가져오기
            for (Reservation r : rm.getAllReservations()) {

                if (r.getUserId().equals(user.getStudentId())) {

                    myReservations.add(r);
                }
            }


            // 예약 내역이 없는 경우
            if (myReservations.isEmpty()) {

                showMessage("예약 내역이 없습니다.");

                return;
            }


            // 날짜순으로 정렬하고
            // 날짜가 같으면 시작 시간순으로 정렬
            myReservations.sort(
                    Comparator.comparing(Reservation::getDate)
                    .thenComparingInt(Reservation::getStartTime));


            // 테이블의 열 이름
            String[] columns = {
                    "날짜",
                    "이용 시간",
                    "예약 제목",
                    "상태"
            };


            // 예약 정보를 저장할 이차원 배열
            String[][] data =
                    new String[myReservations.size()][4];


            // 각 예약 정보를 배열에 저장
            for (int i = 0; i < myReservations.size(); i++) {

                Reservation r = myReservations.get(i);

                data[i][0] = r.getDate().toString();

                data[i][1] = formatTime(r.getStartTime())
                        + " ~ "
                        + formatTime(r.getEndTime());

                data[i][2] = r.getTitle();

                data[i][3] = getReservationStatus(r);
            }


            // 테이블 모델 생성
            DefaultTableModel model =
                    new DefaultTableModel(data, columns) {

                // 표에서 직접 데이터를 수정하지 못하게 설정
                @Override
                public boolean isCellEditable(
                        int row, int column) {

                    return false;
                }
            };


            // 예약 목록 테이블 생성
            JTable table = new JTable(model);

            table.setRowHeight(35);

            table.setFont(new Font(
                    "SansSerif", Font.PLAIN, 13));

            table.getTableHeader().setFont(
                    new Font("SansSerif", Font.BOLD, 13));


            // 한 번에 하나의 예약만 선택 가능
            table.setSelectionMode(
                    ListSelectionModel.SINGLE_SELECTION);


            // 열 너비 설정
            table.getColumnModel().getColumn(0)
                    .setPreferredWidth(120);

            table.getColumnModel().getColumn(1)
                    .setPreferredWidth(150);

            table.getColumnModel().getColumn(2)
                    .setPreferredWidth(200);

            table.getColumnModel().getColumn(3)
                    .setPreferredWidth(100);


            // 열 위치 변경 방지
            table.getTableHeader()
                    .setReorderingAllowed(false);


            // 예약 목록 스크롤
            JScrollPane scrollPane = new JScrollPane(table);

            scrollPane.setPreferredSize(
                    new Dimension(650, 350));


            // 전체 팝업 화면 구성
            JPanel panel = new JPanel(
                    new BorderLayout(10, 10));

            JLabel count = new JLabel(
                    "전체 예약 내역: "
                    + myReservations.size() + "건");

            panel.add(count, BorderLayout.NORTH);

            panel.add(scrollPane, BorderLayout.CENTER);

            panel.add(
                    new JLabel(
                            "관리할 예약을 선택한 후 "
                            + "아래 버튼을 눌러주세요."),
                    BorderLayout.SOUTH);


            // 팝업 버튼
            String[] options = {
                    "상세정보 및 예약 관리",
                    "닫기"
            };


            int choice = JOptionPane.showOptionDialog(
                    this,
                    panel,
                    "내 예약 목록",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    options,
                    options[1]);


            // 닫기 버튼 또는 X 버튼
            if (choice != 0) {

                return;
            }


            // 사용자가 선택한 행 번호
            int selectedRow = table.getSelectedRow();


            // 선택된 예약이 없는 경우
            if (selectedRow == -1) {

                showMessage("예약을 선택해주세요.");

                continue;
            }


            // 선택한 예약 객체 가져오기
            Reservation selectedReservation =
                    myReservations.get(selectedRow);


            // 기존 예약 상세정보 메소드 호출
            showReservation(selectedReservation);


            // while문 처음으로 돌아가
            // 변경된 예약 목록을 다시 생성
        }
    }
    
    // 현재 시간에 따른 예약 상태 반환
    private String getReservationStatus(Reservation r) {

        LocalDateTime now = LocalDateTime.now();


        // 예약 시작 시간
        LocalDateTime start = r.getDate()
                .atStartOfDay()
                .plusMinutes(r.getStartTime());


        // 예약 종료 시간
        LocalDateTime end = r.getDate()
                .atStartOfDay()
                .plusMinutes(r.getEndTime());


        if (now.isBefore(start)) {

            return "예약 예정";

        } else if (now.isBefore(end)) {

            return "이용 중";

        } else {

            return "이용 완료";
        }
    }
}