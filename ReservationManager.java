import java.util.ArrayList;//공통 구현조건.
import java.time.LocalDate;
import java.time.LocalDateTime;
public class ReservationManager {
    // 전체 예약 정보를 저장하는 컬렉션
    private ArrayList<Reservation> reservations
            = new ArrayList<>();
    // 예약 관련 규칙
    private static final int OPEN_TIME = 480;
    private static final int CLOSE_TIME = 1440;
    private static final int TIME_UNIT = 30;
    private static final int MAX_DURATION = 120;
    private static final int MAX_WEEKLY_COUNT = 3;

    // 해당 날짜가 속한 주의 월요일 반환
    public LocalDate getWeekStart(LocalDate date) {
        return date.minusDays(//1~7중 -1 해서
                date.getDayOfWeek().getValue() - 1);
    }

    // 예약 가능한 날짜인지 검사.다다음주 일요일 이후랑 오늘 이전은 거부
    public boolean isValidDate(LocalDate date) {
        if (date == null)
            return false;
        LocalDate today = LocalDate.now();
        LocalDate lastDate = getWeekStart(today)
                .plusWeeks(2).plusDays(6);
        if (date.isBefore(today))
            return false;
        if (date.isAfter(lastDate))
            return false;
        return true;
    }

    // 예약 시간이 시작되었는지 검사
    private boolean hasStarted(LocalDate date, int startTime) {
        return !date.atStartOfDay()
                .plusMinutes(startTime)
                .isAfter(LocalDateTime.now());
    }

    // 특정 회원의 해당 주 예약 횟수 계산
    public int getWeeklyCount(String userId, LocalDate date) {
        LocalDate monday = getWeekStart(date);
        LocalDate sunday = monday.plusDays(6);
        int count = 0;
        for (Reservation r : reservations) {
            if (r.getUserId().equals(userId)
                    && !r.getDate().isBefore(monday)
                    && !r.getDate().isAfter(sunday)) {
                count++;
            }
        }
        return count;//한 주의 예약 횟수 반환
    }

    // 신규 예약 가능 여부 검사 (매개변수 4개)
    public boolean isAvailable(String userId, LocalDate date,
                               int startTime, int endTime) {
        return isAvailable(userId, date, startTime, endTime, null);
    }


    // 예약 가능 여부 검사 (수정 대상 제외 가능)
    private boolean isAvailable(
            String userId, LocalDate date,
            int startTime, int endTime,
            Reservation excluded) {
        return getAvailabilityError(
                userId, date, startTime,
                endTime, excluded) == null;
    }

    private String getAvailabilityError(
            String userId, LocalDate date,
            int startTime, int endTime,
            Reservation excluded) {
        // 날짜가 없는 경우
        if (date == null)
            return "예약 날짜를 선택해주세요.";
        // 과거 날짜 검사
        if (date.isBefore(LocalDate.now()))
            return "이미 지나간 날짜입니다.";
        // 예약 가능 기간 검사
        if (!isValidDate(date))
            return "다다음 주 일요일까지만 예약할 수 있습니다.";
        // 시작 시간과 종료 시간 검사
        if (startTime >= endTime)
            return "종료 시간은 시작 시간보다 늦어야 합니다.";
        // 운영 시간 검사
        if (startTime < OPEN_TIME || endTime > CLOSE_TIME)
            return "운영 시간은 08:00 ~ 24:00입니다.";
        // 30분 단위 검사
        if (startTime % TIME_UNIT != 0
                || endTime % TIME_UNIT != 0)
            return "예약은 30분 단위로 가능합니다.";
        // 최대 이용 시간 검사
        if (endTime - startTime > MAX_DURATION)
            return "최대 이용 시간은 2시간입니다.";
        // 이미 시작된 시간인지 검사
        if (hasStarted(date, startTime))
            return "이미 지나간 시간입니다.";
        // 주간 예약 횟수 검사
        int count = getWeeklyCount(userId, date);
        // 예약 수정 시 기존 예약은 횟수에서 제외
        if (excluded != null
                && getWeekStart(excluded.getDate())
                    .equals(getWeekStart(date))) {
            count--;
        }
        if (count >= MAX_WEEKLY_COUNT)
            return "해당 주의 예약 가능 횟수 3회를 모두 사용했습니다.";
        // 중복 예약 검사
        for (Reservation r : reservations) {
            // 수정 중인 기존 예약은 제외
            if (r == excluded)
                continue;
            if (r.getDate().equals(date)) {
                if (startTime < r.getEndTime()
                        && endTime > r.getStartTime()) {
                    return "이미 다른 예약이 존재하는 시간입니다.";
                }
            }
        }
        // 모든 조건을 만족하면 null 반환
        return null;
    }

    // 실제 예약 등록
    public boolean addReservation(Reservation r) {
        // 잘못된 예약 정보 검사
        if (r == null
                || r.getUserId() == null
                || r.getUserId().isBlank()
                || r.getTitle() == null
                || r.getTitle().isBlank()) {
            return false;
        }
        if (isAvailable(r.getUserId(),
                        r.getDate(),
                        r.getStartTime(),
                        r.getEndTime())) {
            reservations.add(r); //조건 모두 통과시 예약 객체 추가
            return true;
        }
        return false;
    }

    // 특정 날짜의 전체 예약 조회
    public ArrayList<Reservation> getReservations(LocalDate date) {
        ArrayList<Reservation> result = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.getDate().equals(date)) {
                result.add(r);
            }
        }
        return result;
    }

    // 특정 날짜의 특정 시간에 해당하는 예약 검색
    public Reservation findReservation(LocalDate date, int time) {
        for (Reservation r : reservations) {
            if (r.getDate().equals(date)
                    && time >= r.getStartTime()
                    && time < r.getEndTime()) {
                return r;
            }
        }
        return null;
    }

    // 예약 취소
    public boolean cancelReservation(String userId,
                                     LocalDate date,
                                     int time) {
        Reservation r = findReservation(date, time);
        // 예약이 존재하지 않는 경우
        if (r == null)
            return false;
        // 본인의 예약이 아닌 경우
        if (!r.getUserId().equals(userId))
            return false;
        // 이미 시작된 예약인 경우
        if (hasStarted(r.getDate(), r.getStartTime()))
            return false;
        reservations.remove(r);
        return true;
    }

    // 예약 이름 수정
    public boolean updateTitle(String userId,
                               LocalDate date,
                               int time,
                               String newTitle) {
        Reservation r = findReservation(date, time);
        if (r == null)
            return false;
        if (!r.getUserId().equals(userId))
            return false;
        if (hasStarted(r.getDate(), r.getStartTime()))
            return false;
        if (newTitle == null || newTitle.isBlank())
            return false;
        r.setTitle(newTitle);
        return true;
    }

    // 예약 날짜 및 시간 변경
    public boolean updateTime(String userId,
                              LocalDate date,
                              int time,
                              LocalDate newDate,
                              int newStartTime,
                              int newEndTime) {
        // 기존 예약 객체 검색
        Reservation r = findReservation(date, time);
        // 예약이 존재하지 않는 경우
        if (r == null)
            return false;
        // 본인의 예약이 아닌 경우
        if (!r.getUserId().equals(userId))
            return false;
        // 이미 시작된 예약인 경우
        if (hasStarted(r.getDate(), r.getStartTime()))
            return false;
        // 변경하려는 날짜 및 시간이 가능한지 검사
        if (!isAvailable(userId, newDate,
                         newStartTime, newEndTime, r))
            return false;//오버로딩된 메소드가 호출
        // 변경된 정보를 가진 예약 객체 생성
        Reservation newReservation = new Reservation(
                userId,
                r.getTitle(),
                newDate,
                newStartTime,
                newEndTime
        );
        // 기존 예약의 인덱스 검색
        int index = reservations.indexOf(r);
        // 기존 예약을 새로운 예약 객체로 교체
        reservations.set(index, newReservation);
        return true;
    }

    // 전체 예약 목록 반환
    public ArrayList<Reservation> getAllReservations() {
        return new ArrayList<>(reservations);
    }

    // 파일에 저장되어 있던 예약 복원
    boolean restoreReservation(Reservation r) {
        if (r == null
                || r.getDate() == null
                || r.getUserId() == null
                || r.getUserId().isBlank()
                || r.getTitle() == null
                || r.getTitle().isBlank())
            return false;
        int start = r.getStartTime();
        int end = r.getEndTime();
        // 저장된 예약 시간 검증
        if (start < OPEN_TIME || end > CLOSE_TIME
                || start >= end
                || start % TIME_UNIT != 0
                || end % TIME_UNIT != 0
                || end - start > MAX_DURATION)
            return false;
        // 주간 예약 횟수 검사
        if (getWeeklyCount(r.getUserId(), r.getDate())
                >= MAX_WEEKLY_COUNT)
            return false;
        // 다른 예약과 중복되는지 검사
        for (int time = start; time < end; time += TIME_UNIT) {
            if (findReservation(r.getDate(), time) != null)
                return false;
        }
        reservations.add(r);
        return true;
    }

    public String getAddReservationError(Reservation r) {
        if (r == null)
            return "예약 정보가 없습니다.";
        if (r.getUserId() == null
                || r.getUserId().isBlank())
            return "회원 정보가 올바르지 않습니다.";
        if (r.getTitle() == null
                || r.getTitle().isBlank())
            return "예약 제목을 입력해주세요.";
        return getAvailabilityError(
                r.getUserId(),
                r.getDate(),
                r.getStartTime(),
                r.getEndTime(),
                null);
    }

    public String getUpdateTimeError(
            String userId,
            LocalDate date,
            int time,
            LocalDate newDate,
            int newStartTime,
            int newEndTime) {
        Reservation r = findReservation(date, time);
        if (r == null)
            return "존재하지 않는 예약입니다.";
        if (!r.getUserId().equals(userId))
            return "본인의 예약만 변경할 수 있습니다.";
        if (hasStarted(r.getDate(), r.getStartTime()))
            return "이미 시작된 예약은 변경할 수 없습니다.";
        return getAvailabilityError(
                userId,
                newDate,
                newStartTime,
                newEndTime,
                r);
    }
    
 // 변경 전 예약 목록을 복사
    public ArrayList<Reservation> createSnapshot() {

        ArrayList<Reservation> backup = new ArrayList<>();

        for (Reservation r : reservations) {

            backup.add(new Reservation(
                    r.getUserId(),
                    r.getTitle(),
                    r.getDate(),
                    r.getStartTime(),
                    r.getEndTime()
            ));
        }

        return backup;
    }


    // 저장 실패 시 기존 예약 목록으로 복구
    public void restoreSnapshot(ArrayList<Reservation> backup) {

        reservations.clear();

        reservations.addAll(backup);
    }
}
