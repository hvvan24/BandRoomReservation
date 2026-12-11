import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.DateTimeException;
import java.util.Base64;

public class FileManager {

    // 데이터 저장 경로
    private final Path directory;
    private final Path userFile;
    private final Path reservationFile;

    // 생성자
    public FileManager(String folder) {

        directory = Path.of(folder);

        userFile = directory.resolve("users.txt");

        reservationFile =
                directory.resolve("reservations.txt");
    }


    // 문자열을 Base64 형식으로 변환
    private String encodeText(String text) {

        return Base64.getEncoder().encodeToString(
                text.getBytes(StandardCharsets.UTF_8));
    }


    // Base64 문자열을 원래 문자열로 복원
    private String decodeText(String text) {

        return new String(
                Base64.getDecoder().decode(text),
                StandardCharsets.UTF_8);
    }


    // 임시 파일을 기존 파일로 교체
    private void replaceFile(Path tempFile, Path targetFile)
            throws IOException {

        Files.move(
                tempFile,
                targetFile,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);
    }


    // 저장 실패 시 임시 파일 삭제
    private void deleteTempFile(Path tempFile, Throwable error) {

        try {

            Files.deleteIfExists(tempFile);

        } catch (IOException e) {

            error.addSuppressed(e);
        }
    }


    // 회원 정보 저장
    public void saveUsers(UserManager um)
            throws IOException {
    	

    	
        // 폴더가 없다면 자동 생성
        Files.createDirectories(directory);

        // 같은 폴더에 임시 파일 생성
        Path tempFile = Files.createTempFile(
                directory, "users_", ".tmp");

        try {

            // 기존 파일 대신 임시 파일에 작성
            try (BufferedWriter bw = Files.newBufferedWriter(
                    tempFile, StandardCharsets.UTF_8)) {

                for (User u : um.getAllUsers()) {

                    bw.write(u.getStudentId() + "\t"
                            + encodeText(u.getName()) + "\t"
                            + u.getSalt() + "\t"
                            + u.getPasswordHash());

                    bw.newLine();
                }
            }

            // 저장이 완료되면 기존 파일과 교체
            replaceFile(tempFile, userFile);

        } catch (IOException | RuntimeException e) {

            // 저장에 실패하면 임시 파일 삭제
            deleteTempFile(tempFile, e);

            // 호출한 메소드에 예외 전달
            throw e;
        }
    }


    // 회원 정보 불러오기
    public UserManager loadUsers() throws IOException {

        UserManager um = new UserManager();

        // 파일이 없다면 빈 회원 목록 반환
        if (Files.notExists(userFile))
            return um;

        try (BufferedReader br = Files.newBufferedReader(
                userFile, StandardCharsets.UTF_8)) {

            String line;

            int lineNo = 0;

            while ((line = br.readLine()) != null) {

                lineNo++;

                try {

                    // 탭을 기준으로 데이터 분리
                    String[] data = line.split("\t", -1);

                    // 학번, 이름, Salt, 비밀번호 해시
                    if (data.length != 4)
                        throw new IllegalArgumentException();

                    User u = new User(
                            data[0],
                            decodeText(data[1]),
                            data[2],
                            data[3]
                    );

                    // 잘못된 회원 정보 검사
                    if (!um.restoreUser(u))
                        throw new IllegalArgumentException();

                } catch (IllegalArgumentException e) {

                    throw new IOException(
                            "회원 파일 오류: "
                            + lineNo + "번째 줄", e);
                }
            }
        }

        return um;
    }


    // 예약 정보 저장
    public void saveReservations(ReservationManager rm)throws IOException {
    	
    	
    	
        Files.createDirectories(directory);

        // 예약 정보를 저장할 임시 파일 생성
        Path tempFile = Files.createTempFile(
                directory, "reservations_", ".tmp");

        try {

            // 임시 파일에 모든 예약 정보 저장
            try (BufferedWriter bw = Files.newBufferedWriter(
                    tempFile, StandardCharsets.UTF_8)) {

                for (Reservation r : rm.getAllReservations()) {

                    bw.write(r.getUserId() + "\t"
                            + encodeText(r.getTitle()) + "\t"
                            + r.getDate() + "\t"
                            + r.getStartTime() + "\t"
                            + r.getEndTime());

                    bw.newLine();
                }
            }

            // 모든 정보 저장 성공 후 기존 파일 교체
            replaceFile(tempFile, reservationFile);

        } catch (IOException | RuntimeException e) {

            // 저장 실패 시 임시 파일 삭제
            deleteTempFile(tempFile, e);

            throw e;
        }
    }


    // 예약 정보 불러오기
    public ReservationManager loadReservations(UserManager um)
            throws IOException {

        ReservationManager rm = new ReservationManager();

        // 예약 파일이 없다면 빈 예약 목록 반환
        if (Files.notExists(reservationFile))
            return rm;

        try (BufferedReader br = Files.newBufferedReader(
                reservationFile, StandardCharsets.UTF_8)) {

            String line;

            int lineNo = 0;

            while ((line = br.readLine()) != null) {

                lineNo++;

                try {

                    String[] data = line.split("\t", -1);

                    // 데이터 형식 및 회원 존재 여부 검사
                    if (data.length != 5
                            || um.findUser(data[0]) == null)
                        throw new IllegalArgumentException();

                    // 문자열 데이터를 예약 객체로 복원
                    Reservation r = new Reservation(
                            data[0],
                            decodeText(data[1]),
                            LocalDate.parse(data[2]),
                            Integer.parseInt(data[3]),
                            Integer.parseInt(data[4])
                    );

                    // 잘못된 예약 정보 검사
                    if (!rm.restoreReservation(r))
                        throw new IllegalArgumentException();
                    

                } catch (IllegalArgumentException | DateTimeException e) {

                    throw new IOException(
                            "예약 파일 오류: "
                            + lineNo + "번째 줄", e);
                }
            }
        }

        return rm;
    }
}